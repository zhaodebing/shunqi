# 瞬启

> 把开屏广告跳过去，然后什么都不做。

瞬启是一个**只做开屏广告跳过**的 Android 应用。它把两套引擎合在一起用：

- **瞬启识别**：进入页面后直接找「跳过」类文字按钮，命中就点。逻辑移植自「自动跳过 / 三楼跳跃」，包含文字归一化、广告容器空按钮、控件 id 三条匹配链，以及全屏窗口、滚动列表、CTA 词、面积、冷却等一整套防误触。
- **规则引擎**：GKD 的订阅规则（`gkd-kit/gkd`），订阅 JSON 字段与上游完全兼容，导入现有订阅即可用。

两套引擎由**应用级策略**调度，每个应用可以单独选：仅瞬启 / 仅规则 / 双引擎叠加，另有「禁用应用」名单。

## 特性

| | |
|---|---|
| 体积 | 约 3.3 MB，单 ABI（arm64-v8a），仅中文 |
| 网络 | 除订阅更新外不联网；不上报、不收集任何数据 |
| 权限 | 无障碍 + 通知 + 震动，仅此而已 |
| 授权 | 免 root：应用内无线调试配对（ADB）/ 电脑 ADB / Shizuku |
| 规则 | 订阅规则 + 本地规则，字段与上游 GKD 完全兼容 |

## 安装

从 [Releases](https://github.com/) 下载 APK，安装后：

1. 打开无障碍服务（首页状态卡会引导）
2. 需要更强能力时，进「ADB 授权」做一次应用内配对
3. 导入订阅链接，或直接在「瞬启熔炉」里逐个应用调策略

## 构建

需要 JDK 17 与 Android SDK 36+：

```bash
./gradlew :gkd-android:assembleGkdRelease
```

产物在 `gkd-android/build/outputs/apk/gkd/release/`。

> 注意：上游用 `remap` 插件在构建期重映射隐藏 API 类型，本项目改用 `compileOnly(project(":gkd-hidden-api"))` + 构建后 dex 重映射（`tools/`）。若直接使用产物，请先跑 `tools/remap-apk.sh`，否则特权路径会 `NoClassDefFoundError`。

## 目录

```
gkd-app/        UI 与业务（识别引擎在 identify/，界面在 ui/sq/）
gkd-selector/   规则选择器
gkd-db/         Room 数据库
gkd-android/    APK 壳、资源、清单
gkd-hidden-api/ 隐藏 API 编译期桩
tools/          dex 重映射与重打包
docs/           落地页
```

## 许可

GPL-3.0-only。上游项目：[gkd-kit/gkd](https://github.com/gkd-kit/gkd)。
样式与识别逻辑参考了早期的「自动跳过 / 三楼跳跃」，代码全部按本工程规范重写。
