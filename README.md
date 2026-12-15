# 2026-Autumn-Aberdeen-6-Seeking

**FitBite 3.1.0 · Android**

基于设计交接包实现的 Kotlin + Jetpack Compose Android 应用。

## 安装包
仓库根目录提供可直接安装的 [FitBite_3.1.0.apk](FitBite_3.1.0.apk)（包名 `com.group6.fitbite`，versionCode 4）。

- 支持 Android 8.0（API 26）及以上。
- 由当前源码以 Debug 方式构建并使用 Android Debug 签名，适合课堂展示和侧载安装。若设备上已安装过使用其他电脑调试签名的同包名 FitBite，需要先卸载旧版；正式发布需替换为正式签名。
- SHA-256：`E557A5A5E9E6E8592EFAB36592F5AF278E88108A4F6759D26287EA8223B8909E`。

仓库根目录同时保留了课程展示 PPT、界面演示视频和商业计划书等资料。

## 环境要求
- Android Studio
- JDK 17（本次使用 17.0.21.1）
- Android SDK Platform 36
- Android Build Tools 36.0.0
- Gradle Wrapper 8.13
- Android Gradle Plugin 8.9.2、Kotlin 2.1.20

工程使用 Gradle Wrapper，不需要单独安装 Gradle。

## 首次打开
1. 在 Android Studio 中选择 `Open`。
2. 打开本目录（Android 工程根目录；若从交付压缩包解压，则打开其中的 `FitBiteApp` 目录）。
3. 等待 Gradle Sync 完成。
4. 如果没有 `local.properties`，Android Studio 通常会自动生成；也可以参考 `local.properties.example`。
5. 准备一个 Android 8.0（API 26）以上模拟器或真机。
6. 运行 `app` 配置。

请在 Android Studio 的 Gradle 设置中选择 JDK 17。首次同步需要下载依赖，本机有完整缓存时可附加 `--offline`。

## 命令行构建
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleDebugAndroidTest lintDebug
```

构建产物：
`app/build/outputs/apk/debug/app-debug.apk`

标准版包名为 `com.group6.fitbite`。需要保留 3.0 版时，使用 ` .\gradlew.bat -PparallelInstall=true assembleDebug` 构建并存版 `com.group6.fitbite.preview`，桌面显示 FitBite 3.1。两种构建共用输出位置，后一次会替换前一次的产物。签名不同无法覆盖安装，并存版使用独立存储。

在专用测试模拟器上可运行 ` .\gradlew.bat connectedDebugAndroidTest`。设备测试包括同餐更新、跨日和零热量、保存失败回滚、损坏文件保护、照片方向与采样、PDF 分页与 CSV 转义。

## 已实现功能
- 品牌启动动效。
- 今天总览、餐食计划、食物库、实际份量记录。
- 计划与实际记录分离，实际份量不会覆盖计划。
- 训练日/休息日、模板复用、自定义包装标签食物。
- 食物库内提供“拍照识别食物”入口，拍照或相册选图后离线初筛，显示最多 3 项候选。特征不足时可重拍或手动搜索。
- 计划和复盘均支持跨周选日。按所选日期向前统计七天，PDF 有逐日对照和分页明细，CSV 有完整明细。
- 新安装从空记录开始。在计划页可选用示例四餐，确认实际份量后再计入摄入。点“改计划”可编辑计划克数，填 0 可移出计划。
- 本地 JSON 使用 AtomicFile 保存，写入后校验。相同应用数据目录下首次读取时兼容旧版 SharedPreferences 的 state 字段。损坏的数据会保留并阻止覆盖。

## 调试重点
- 启动动效是否完整播放并进入首页。
- 相机拍照、相册选图、识别结果和份量保存是否顺畅。
- PDF 报告中文显示是否正常。
- CSV 是否能被 Excel 正确打开。
- 系统分享面板能否收到 PDF/CSV。
- 连续保存同一餐是否会重复计数。
- 无记录日期在复盘图中是否仍显示留白。

## 向模拟器添加测试图片
FitBite 的“从相册选择”使用系统 Photo Picker，它显示的是 **MediaStore 已索引**的图片，而不是直接读取文件夹。通过 Android Studio 的 Device Explorer 把图片复制到 `/sdcard/Pictures/FitBite/` 后，文件虽然已经在模拟器里，但系统相册不会自动刷新；重启模拟器也不一定能触发扫描，所以会出现“文件在，但相册看不到”的情况。

复制完成后，在本工程根目录运行：

```powershell
.\tools\refresh-emulator-gallery.ps1
```

也可以直接双击 `tools\refresh-emulator-gallery.bat`。脚本会找到当前模拟器，向 `/sdcard/Pictures/FitBite/` 下的文件发送 `MEDIA_SCANNER_SCAN_FILE` 广播，并列出已索引图片的尺寸。随后打开“拍照识别 → 从相册选择”，新图片会出现在 Recent 顶部。如果同时连接了多个设备，可指定：

```powershell
.\tools\refresh-emulator-gallery.ps1 -Device emulator-5554
```

新图片复制进去后不需要重启模拟器，只需要执行一次刷新。

## 边界
- 食物识别使用本地颜色/亮度启发式分析，不是生产级训练模型，必须允许用户人工校正。
- 营养值为通用示例估算，不构成医疗或营养处方。
- APK 为调试签名版本，正式发布需替换签名。
