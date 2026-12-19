# 变更日志（CHANGELOG）

本文件记录环信 UIKit 5.x Android Demo（`android-demo`）的版本迭代历史。

## [0.1.0] - 2026-12-20

- **修改人**：Android 端主程
- **修改版本**：`0.1.0`（一期集成版）
- **修改内容**：
  1. 在 `settings.gradle.kts` 中通过 `includeBuild("../easemob-uikit-Android5.x")` 本地组合构建集成 `io.github.easemobcommunity:emkit:0.1.0`。
  2. 更新 `DemoApplication`，由宿主直接初始化环信 5.2.1 SDK 后调用 `EmKitSdk.setup`，通过 `tokenProvider` 对接本地 `server-demo`（`http://10.0.2.2:3000/api/login`）。
  3. 更新 `MainActivity`，实现登录页与登录后的 `EmKitHomeScreen` 完整呈现，并在宿主层监听 `feature.unavailable`（提示“下期见”）、`feature.custom` 与 `feedback` 事件。
  4. 在 `AndroidManifest.xml` 开启 `usesCleartextTraffic="true"` 以支持模拟器访问本地 `server-demo`，并通过 `./gradlew assembleDebug` 验证编译打包成功。
