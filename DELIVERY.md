# 瞬启 1.0.0 · 交付说明

构建时间 2026-12-04　｜　包名 `com.shunqi.app`　｜　versionName 1.0.0 (code 100)　｜　minSdk 26 / targetSdk 37

---

## 一、产物

| 文件 | 说明 |
|---|---|
| `shunqi-1.0.0.apk` | 3,316,655 B（3.16 MiB），已签名（证书与灵犀同一把，SHA-256 指纹见构建日志） |
| `shunqi-src-1.0.0.tar.gz` | 完整源码（GPL-3.0） |

sha256：见聊天消息。

---

## 二、体积对比（实测，非估算）

| 项目 | GKD 1.13.2 官方包 | 本树原样编译（基线） | 瞬启 1.0.0 | 相对基线 |
|---|---|---|---|---|
| APK | 4,519,928 B | **4,889,146 B** | **3,316,655 B** | **−1,572,491 B（−32.2%）** |
| `classes.dex`（未压缩） | 8.20 MB | 8.54 MB | 5.79 MB | −2.75 MB（−32%） |
| `assets` | 255 KB | 1.9 MB | 435 KB | −1.47 MB |
| `res` | 136 KB | 111 KB | 71.5 KB | −40 KB |
| `lib`（arm64 only） | 74 KB | 39 KB | 39 KB | 0 |
| 语言 | zh+en | zh+en | **仅中文** | — |

主要来源：删内置订阅 `gkd.json5`（1.41 MB）、删调试/快照/日志/桌面端代码（dex −2.75 MB）、删 ktor-server / telephoto / paging / gif 等依赖。

**内存**：`dumpsys meminfo` 需要真机 + adb/Shizuku，沙箱里没有设备，无法给出实测值。装好后可用：
```sh
adb shell dumpsys meminfo com.shunqi.app | head -30
```
或者手机上有 Shizuku 时告诉我，我直接跑 `android-shizuku-cli exec dumpsys meminfo com.shunqi.app` 取数。
代码层面的削减依据：去掉了 3 个常驻前台服务（HTTP 调试服务、事件监控、匹配诊断）、去掉了 ktor server / Coil 的 Gif 解码器 / 图片放大库；订阅与规则保持 `Loadable` 懒加载，无事件时不轮询。

---

## 三、首页只有 5 个入口

1. **服务状态卡**：运行中/已停止 + 全局开关 + 已跳过 / 规则组 / 覆盖应用 三个数字 + 工作模式
2. **订阅规则**：列表（名称、规则数、更新时间）、开关、⋮ 立即更新/删除、右上角「更新」「+」
3. **本地规则**：本地订阅（id = −2）的规则组，新建/编辑/删除
4. **ADB 授权**：应用内配对 + 状态检测 + 四条命令一键复制
5. **保活与通知** → 常驻通知、命中提示、电池优化白名单、自启动、工作模式、关于

层级不超过两层；配色 `#16804A` 绿 / 白 / `#F5F7F5` 灰，圆角 18dp 卡片、1px 描边、无渐变无插图。

---

## 四、ADB 授权怎么做

**A. 应用内配对（推荐，免电脑常驻）**
1. 设置 → 关于手机 → 连点版本号 7 次，打开开发者选项
2. 开发者选项 → 无线调试 → 打开，进入「使用配对码配对设备」
3. 瞬启 → ADB 授权 → 开始配对，把六位配对码和端口填进去
4. 回到首页，状态卡显示「运行中」，工作模式为「自动化（Shizuku）」

**B. 电脑 ADB（不想装 Shizuku 时）**
ADB 页里四条命令按顺序复制执行：
```sh
adb shell pm grant com.shunqi.app android.permission.WRITE_SECURE_SETTINGS
adb shell appops set com.shunqi.app SYSTEM_ALERT_WINDOW allow
adb shell dumpsys deviceidle whitelist +com.shunqi.app
adb shell settings put secure enabled_accessibility_services com.shunqi.app/com.google.android.accessibility.selecttospeak.SelectToSpeakService
```
执行后回到 ADB 页，四行状态会变成「已授权/已开启」。

**C. 纯无障碍模式**：不配对也能用，只是点击手势走无障碍注入；Adb 页第一行「无障碍服务」点一下直接跳到系统设置。

---

## 五、保留 / 删除 / 改造清单

### 保留（原样，未改语义）
- `gkd-selector`：选择器全语法（text/desc/viewId/classes/index/depth/bounds、`+` 链式、`>` 子节点…）
- `matching/**`：`AndroidMatchHost`、`RuleQuery`、`ActionPerformer`、规则状态机（actionCd / actionMaximum / matchTime / resetTime / priorityTime / stopWhenTrue）、手势注入
- `model/**` + `subscription/**`：订阅 JSON 全字段（一个没删、没改名），本地订阅 id = −2，导入/更新/启停/删除
- `priv/**` + `priv-kit` + Shizuku：特权注入、ADB 配对、AppOps、包管理
- `A11yService` / `StatusService` / `TrackService` / 通知、保活、数据库、设置存储

### 删除（代码已不在 APK 内，R8 后 dex 中检索不到符号）
| 类别 | 内容 |
|---|---|
| 开发者/调试 | `development/`（桌面模拟导出）、`ui/log/`（A11y 事件日志、匹配调试、活动日志）、`DebugSettingsPage`、`AdvancedPage`、`MatchDebugRoute`、`DebugService`、`MatchDiagnosticService`、匹配/快照/事件三个磁贴 |
| 快照 | `ui/snapshot/`（节点层级树、属性查看器、高亮、分组、分享）、`ui/upload/`（GitHub 上传） |
| 崩溃/日志 | 崩溃报告页、日志查看器、分享日志 |
| 其它 | 图片预览页、WebView 页、备份/恢复页、在线更新页、打赏页、应用白名单/服务范围页、外观/接口/触控优化页、外部调用页、桌面端 `jvmMain` 整树（85 文件 7,893 行） |
| 依赖 | ktor-server-core/cio/content-negotiation、telephoto-zoomable、paging-compose、coil-gif 之外的冗余项、morph 动画图标（保留组件但未接入） |

### 改造（新写）
- `ui/sq/` 六个页面 + 设计系统（`SqUi.kt`）：首页、订阅、本地规则、ADB、保活、关于
- `ui/style/Theme.kt`：固定品牌配色，关掉动态取色
- `AppRoute.kt` / `GkAppNavigation.kt`：路由从 30+ 精简到 19 条，只留两层
- 应用名「瞬启」、闪电图标、`applicationId com.shunqi.app`

---

## 六、验收自检（如实）

| 项 | 结果 |
|---|---|
| 1. 导入订阅 → 解析/启停/命中/执行 | **代码路径未改**（`SubscriptionRepository` + `AndroidMatchHost` 一行没动）；本沙箱无设备，**未真机验证** |
| 2. 本地新增规则生效 | 走上游 `UpsertRuleGroupPage`（写入 id=−2 本地订阅），路由与保存逻辑保留；**未真机验证** |
| 3. ADB 授权链路 | 应用内配对沿用 priv-kit `PrivilegeScaffold`（含无线调试配对）；命令生成/复制/状态检测为新写；**未真机验证** |
| 4. 无调试页面/入口 | 全工程检索：`MatchDebugPage` / `SnapshotPage` / `DebugSettingsPage` / `GkSnapshotNodeInspector` 在 dex 中符号数为 **0**；界面无「调试/开发者/测试/性能」字样 |
| 5. 体积下降 | **−32.2%**（见上表） |
| 6. 只保留中文 | composeResources 只剩 `values/`（中文 1,208 条），localeFilters=zh |
| 7. 安装/启动/常驻不崩 | **未验证**（无设备）。这是本次唯一没做到的自检项 |

---

## 七、已知限制

1. **没在真机跑过**。我这边只有 PRoot 沙箱，没有 adb 设备。装机后第一件事建议：开关一次无障碍服务 → 导入一条订阅 → 打开一个带开屏的应用看能否跳过。
2. **引擎内部的诊断采集代码还在**（`matching/diagnostics/**`）：它被查询与节点观测链路依赖，硬删会动到匹配核心（违反"兼容性不缩水"）。现在没有任何入口能启动它，关闭时零开销。
3. **adb 命令执行**：应用内不驱动 adb server（无 USB host），命令需要粘贴到电脑终端；手机端自动化走 Shizuku/配对。
4. **更新检查已移除**：不联网查版本，也不上报任何数据。
5. 证书与「灵犀跳跃」同一把（`release.jks`），首次安装是全新包名，不影响已有应用。

---

# 1.1.0 · 瞬启识别（快速关键词跳过）

- 新增识别引擎、应用级策略路由、统一反馈路径、两个配置入口。
- APK：3,333,039 B（比 1.0.0 +16,384 B，+0.5%）。
- 数据库 v19 → v20（新增 `app_strategy` 表），自动迁移，未启用 destructive migration；
  `:gkd-db:jvmTest` 10 个迁移用例全通过（failures=0）。
- 识别窗口 1.5s / 补探 0-120-320-700ms / 同应用 2s 冷却；跨引擎去重 800ms。
- 关键词：内置 12 条，可编辑；繁体与倒计时前缀归一化。
