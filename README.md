# NovaPad Native Agent OS（小米平板 5 Pro 原生桌面工程）

这是一个真正可编译为 Android `.apk`、并注册为系统默认桌面（`CATEGORY_HOME`）的 **Kotlin + Jetpack Compose** 工程，专门针对小米平板 5 Pro（16:10 横屏）设计。

## 它如何直接与系统和硬件交互？

1. **接管系统桌面**：`AndroidManifest.xml` 中声明了 `android.intent.category.HOME`，安装后可在小米 HyperOS / MIUI 的「设置 → 桌面 → 默认桌面」里直接切换为本系统。
2. **检索并拉起本机所有 App**：通过 `PackageManager.queryIntentActivities` 扫描平板已安装的真实应用（微信、WPS、笔记等），一句话即可直接通过系统 `Intent` 启动。
3. **系统硬件与状态控制**：
   - `BatteryManager` 实时读取平板真实电量。
   - `AudioManager` 直接调节媒体音量并呼出系统音量条。
   - `NotificationManager` 直接开关系统级勿扰模式（DND）。
   - `SpeechRecognizer` 调用 Android 原生语音识别引擎。
4. **跨应用无障碍调度**：内置 `AgentAccessibilityService`，授权后可监听前台应用并调用 `GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN` 触发真机分屏。

## 编译与安装步骤

1. 使用 **Android Studio** 打开解压后的 `NovaPadAgentLauncher` 文件夹，等待 Gradle 同步完成。
2. 小米平板 5 Pro 开启「开发者选项 → USB 调试」，用数据线连接电脑。
3. 在 Android Studio 点击 **Run (▶)**，或执行 `./gradlew assembleDebug` 生成 APK 后安装到平板。
4. 首次打开后，点击右上角「设为默认桌面」以及「无障碍授权」，即可体验原生级 AI 桌面调度。
