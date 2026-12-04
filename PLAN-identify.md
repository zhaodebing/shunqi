# 瞬启识别 · 改造前梳理与方案（待确认）

日期 2026-12-04　｜　工程 `/var/minis/workspace/shunqi`　｜　版本 1.0.0（code 100）　｜　包名 `com.shunqi.app`

---

## 一、现有链路梳理（读代码得出，非推测）

### 1.1 无障碍事件入口（唯一）

```
A11yService.onAccessibilityEvent(event)
  └─ if (connected) matchHost.onA11yEvent(event)      // service/A11yService.kt:99
```

`AndroidMatchHost.onA11yEvent`（matching/AndroidMatchHost.kt:216）内部顺序：

1. 丢弃自己应用的事件、recordCount 等噪音（`event.isUseful()`）
2. `effective` 判定（服务是否有效、前台是否已知）
3. `MatchingRuntime.inputs.acceptAccessibility(...)` —— 决定这条事件是否进入匹配
4. `queryAction(...)` —— 规则查询 + 动作执行
5. `completed(rule, target, result)`（:1010-1024）—— 提交命中：
   - `rule.trigger()`
   - `SettingsRepository.incrementActionCount()`
   - `AndroidToastUtils.showAction(rule, work.id)`
   - `addActionLog(...)` 写 `action_log`

**结论**：事件只有一个漏斗，识别引擎挂在第 2 步之后、第 3 步之前即可同时看到全部事件，又不改动规则判定。

### 1.2 反馈与计数现状

| 项 | 现状 | 位置 |
|---|---|---|
| 命中计数 | 文件 KV，`StateFlow<Long>`，全局一个数 | `SettingsRepository.actionCount`(:373) / `incrementActionCount()`(:432) |
| 横幅提示 | `AndroidToastUtils.showAction()`，读 `toastWhenClick` / `actionToast` 模板 / `useSystemToast` | util/AndroidToastUtils.kt:111 |
| 震动 | **全工程 0 处**（`grep -r Vibrator` 无结果） | — |
| 通知 | 只有 `StatusService` 常驻通知；无"跳过通知" | service/StatusService.kt |
| 命中记录 | `action_log` 表（subsId/appId/groupKey/时间） | gkd-db/ActionLog.kt |

**问题**：计数、提示、记录三件事直接写在 `completed` 回调里，识别引擎一旦复用就得复制这段逻辑 —— 正是需求要收口的地方。

### 1.3 可复用资产

- `AppInfoRepository`：已安装应用 + 名称 + 图标（清单页直接用）
- `AndroidForegroundState`：当前前台 app / 页面
- `MatchCoordinator`：协程调度与去重的现成范式
- `SettingsRepository`：文件 KV + StateFlow，写即生效
- Room v19 + 自动迁移机制（新增表只需 v20 + `AutoMigration(19,20)`）

---

## 二、旧软件参考结论（`me.angeldevil.autoskip` 3.4.5）

解包结果：`classes.dex` 2.35 MB，minSdk 21 / targetSdk 28，三个无障碍服务（普通版 / 坐标版 / 前台保活）。

**词表（从 dex 字符串提取，共 20+ 变体）**：跳过、跳過、略過、跳过广告、广告跳过、快速跳过、点击跳过、點擊跳過、點擊略過、跳過廣告、略過廣告、关闭广告、关闭此广告、秒跳过、秒后跳过、s后跳过、秒后关闭、青少年模式…

**采纳（思路）**
1. 关键词族要含繁体（跳过 / 跳過 / 略過）与"倒计时前缀"（`3s后跳过`、`跳过 5`）→ 用归一化 + 正则而非穷举字符串；
2. 入场后短窗口内多次补探（旧版靠轮询，我们换成"入场后固定几个补探点 + 超时即停"）；
3. 命中后短冷却，避免连点。

**不采纳（架构冲突）**
- 轮询 / `handler.postDelayed` 循环 → 改用事件驱动 + 一次 `delay` 链
- 坐标点击兜底（旧版"坐标版"服务）→ 误触率高，且我们有真实手势注入，只在节点不可点时用父节点点击
- 硬编码词表、静态广播、`Context` 静态持有

---

## 三、新增模块清单

### 3.1 commonMain `li/gkd/app/identify/`（引擎，纯逻辑、可测）

| 类 | 职责 |
|---|---|
| `IdentifyKeyword.kt` | `data class(text, enabled, order)` |
| `IdentifyKeywords.kt` | 默认词表、归一化（去空格/全半角/去标点/去倒计时前缀）、编译成匹配器 |
| `IdentifyNode.kt` | 抽象节点（text/desc/clickable/bounds/visible/enabled/children），给引擎与测试用 |
| `IdentifyEngine.kt` | 扫描一棵树 → 候选打分（文本完全等于关键词 > 包含 > desc）→ 返回命中节点与理由 |
| `AppStrategy.kt` | `enum Mode { IDENTIFY_FIRST, IDENTIFY_ONLY, RULE_ONLY, BOTH }` + `AppStrategy(packageName, mode, updatedAt)` |
| `AppStrategyStore.kt` | Room 表读写 + 进程内 `StateFlow<Map<String, Mode>>` 缓存（事件路径 O(1)） |
| `SkipRouter.kt` | 策略 → `Plan(identify: Boolean, rules: Boolean)`，默认 `IDENTIFY_FIRST` |
| `SkipDedup.kt` | 跨引擎去重：`(package, nodeSignature)` + 800ms 冷却；规则侧执行前也查一次 |
| `FeedbackManager.kt` | `expect` 统一反馈接口：`onSkip(SkipEvent)`（含来源、应用、规则名、节点） |

### 3.2 androidMain `li/gkd/app/identify/`（平台实现）

| 类 | 职责 |
|---|---|
| `IdentifyAccessibilityScanner.kt` | `AccessibilityNodeInfo` 遍历（节点预算 3000、深度上限、跳过不可见/禁用），在 `Dispatchers.Default` 上跑 |
| `IdentifyRuntime.kt` | 窗口调度：入场 0 / 120 / 320 / 700 ms 四个补探点，1.5 s 关闭；同一 app 2 s 内不重复起窗；命中即停 |
| `FeedbackManager.android.kt` | 计数 + `Vibrator`（API 31 用 `VibratorManager`）+ 横幅（复用 `AndroidToastUtils`），主线程派发 |

### 3.3 gkd-db

- `AppStrategyEntity(packageName PK, mode Int, updatedAt Long)` + DAO（upsert / delete / observeAll）
- `AppDb` v19 → v20，`AutoMigration(from = 19, to = 20)`
- `ActionLogDao.countByAppId(appId): Flow<Int>`（只加查询，不改表）

### 3.4 UI（沿用 `ui/sq` 体系）

| 页面 | 内容 |
|---|---|
| `SqStubbornPage`（顽固开屏） | 应用列表 + 勾选框；勾选 = 写 `RULE_ONLY`，取消 = 删除记录回默认 |
| `SqForgePage`（瞬启熔炉） | 顶部全局默认模式选择；搜索框；每项右侧当前模式 + 命中次数；点开选四种模式 |
| 首页 | 「规则」组下加两行：`顽固开屏`（右侧 `N 个应用仅规则`）、`瞬启熔炉`（右侧 `默认瞬启优先`） |
| `SqSettingsPage` | 加一个「跳过时震动」开关（唯一新增配置项） |

---

## 四、改动点清单（按文件）

| 文件 | 改动 | 影响 |
|---|---|---|
| `service/A11yService.kt` | 不改 | — |
| `matching/AndroidMatchHost.kt` | ① `onA11yEvent` 第 2 步后插入 `router.plan()`；② `compiled`→`completed` 改用 `FeedbackManager.onSkip`；③ 执行前查 `SkipDedup` | 规则判定逻辑不变，只加前置闸门与后置反馈 |
| `util/AndroidToastUtils.kt` | `showAction` 增加 `text` 重载，供 FeedbackManager 调用；原方法保留 | 向后兼容 |
| `settings/SettingsStore.kt` | 新增 `vibrateOnSkip: Boolean = true`、`identifyEnabled: Boolean = true`、`identifyKeywords: List<IdentifyKeyword>`（默认 null = 用内置表）、`defaultSkipMode: Int = 0` | 序列化字段带默认值，旧配置文件可读 |
| `settings/SettingsRepository.kt` | 透传上述字段的更新方法 | — |
| `AppRoute.kt` / `GkAppNavigation.kt` | 新增 `StubbornPageRoute`、`ForgePageRoute` | 路由 19 → 21 条 |
| `ui/sq/SqHomePage.kt` | 规则组加两行 | — |
| `ui/sq/SqSettingsPage.kt` | 加震动开关 | — |
| `AndroidManifest.xml` | 加 `android.permission.VIBRATE` | 安装期权限，无需动态申请 |
| `gkd-db/AppDb.kt` + 新实体/DAO | v20 迁移 | 老库自动升级 |

**不做**：不改 `gkd-selector`、不改 `RuleQuery` / `ActionPerformer` 的匹配与动作语义、不动订阅结构与 `action_log` 表结构。

---

## 五、识别算法（要点的具体化）

1. **触发条件**（轻量，事件线程内判断）
   - `eventType == WINDOW_STATE_CHANGED`（或前台 app 变化）
   - `packageName` ≠ 自己、≠ 桌面
   - 策略允许识别（`IDENTIFY_FIRST` / `IDENTIFY_ONLY` / `BOTH`）
   - 距上次起窗 > 2 s
2. **扫描**（后台，单线程 dispatcher，可取消）
   - 用 `rootInActiveWindow` + `windows` 里同包的根，节点预算 3000
   - 收集：`text` 或 `contentDescription` 命中词表，长度 ≤ 12 字，`isVisibleToUser`，`isEnabled`，bounds 在屏内且面积 < 45% 屏
   - 可点击性：节点 `isClickable`，否则向上找 1~2 层可点击父；都不可点 → 用 `ACTION_CLICK` 兜底，仍失败则放弃（**不做坐标点击**）
3. **打分**：完全等于关键词 100 / 以关键词开头 80 / 包含 60；同分取面积小者（更像按钮）
4. **补探**：0 / 120 / 320 / 700 ms；任一次命中即停窗
5. **命中后**：`SkipDedup.mark()` → `FeedbackManager.onSkip(source = IDENTIFY)` → 结束窗口
6. **未命中**：窗口结束（1.5 s）后按策略决定是否让规则继续 —— 注意规则链路本身是**并行的**（`IDENTIFY_FIRST` 下规则不等识别结束，靠 `SkipDedup` 保证不重复点），这是保证"快"的关键。

---

## 六、风险点

1. **误点正文**：只在入场窗口内识别 + 文本短 + 面积小 + 可点击，三道闸；仍可能有顽固应用误判，用「顽固开屏」一键切 `RULE_ONLY` 兜底。
2. **两个引擎抢同一个按钮**：`SkipDedup` 以 `(package, text, bounds)` 为签名，800 ms 内两侧都拒；规则侧在 `ActionPerformer` 执行前查，识别侧在点击前查。
3. **事件洪峰**：识别只在窗口内跑且同 app 2 s 冷却；扫描在后台，不占无障碍回调线程。
4. **`IDENTIFY_ONLY` 要真正屏蔽规则**：闸门放在 `onA11yEvent`（不把事件喂给 `MatchingRuntime.inputs.acceptAccessibility`），规则状态机不受影响，切回默认立即恢复。
5. **Room 迁移**：v20 自动迁移只加表，风险低；升级前会先跑一次老库打开测试。
6. **震动**：需要 `VIBRATE` 权限；低端机 `Vibrator.hasVibrator()` 判空。

---

## 七、验收对照（实现后逐条填结果）

| 验收项 | 验证方式 |
|---|---|
| 1 开屏「跳过」快速命中 | 真机 + `logcat` 时间戳（入场 → 点击 < 300 ms） |
| 2 未命中转规则兜底 | 选一个规则能跳、识别跳不过的应用（豆瓣） |
| 3 四种模式行为 | 逐个应用切换后观察是否只走对应引擎 |
| 4 两入口双向同步 | 勾选顽固开屏 → 熔炉显示"仅规则"，重启后仍在 |
| 5 反馈一致 | 两个引擎各命中一次，比较震动/横幅/计数 |
| 6 原有功能不受影响 | 订阅导入、本地规则、ADB 配对回归 |
| 7 无泄漏/无卡顿 | `dumpsys meminfo` 前后对比 + 主线程 trace |
| 8 无调试残留 | 全工程检索 |

---

## 八、需要你拍板的 4 件事（括号内是我的默认）

1. **策略存储**：Room 新表 `app_strategy`（推荐，带 updatedAt、可查询）—— 还是塞进设置 JSON？
2. **每秒跳过通知**：只做「横幅 + 震动 + 计数」（推荐，不刷通知栏）—— 还是每次跳过发一条系统通知？
3. **识别窗口**：1.5 s 关闭、4 个补探点（0/120/320/700 ms）—— 要不要更长（2.5 s）以照顾慢开屏？
4. **默认词表**：内置 12 条（跳过 / 跳过广告 / 跳过视频 / 跳过片头 / 跳过引导 / 跳过本篇 / 关闭广告 / 广告关闭 / 跳過 / 略過 / 略過廣告 / 點擊跳過），用户可增删 —— 要不要把旧版的"青少年模式"也并进识别？
