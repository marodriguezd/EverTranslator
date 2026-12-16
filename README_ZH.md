# EverTranslator

<div align="center">

<img src="materials/mipmap-xxhdpi/icon.png" alt="EverTranslator 图标" width="128" height="128" />

### Android 屏幕 OCR 与翻译

[![最新版本](https://img.shields.io/github/v/release/marodriguezd/EverTranslator?style=for-the-badge&color=007ACC&logo=github)](https://github.com/marodriguezd/EverTranslator/releases/latest)
[![构建状态](https://img.shields.io/github/actions/workflow/status/marodriguezd/EverTranslator/ci.yml?branch=master&style=for-the-badge&logo=github-actions&logoColor=white)](https://github.com/marodriguezd/EverTranslator/actions/workflows/ci.yml)
[![许可证：GPL v3](https://img.shields.io/badge/License-GPL_v3-blue.svg?style=for-the-badge)](LICENSE)
[![平台](https://img.shields.io/badge/Platform-Android%205.0%2B-green.svg?style=for-the-badge&logo=android)](https://developer.android.com)

</div>

[English](README.md) · [Español](README_ES.md) · [Deutsch](README_DE.md) · [Français](README_FR.md) · [Italiano](README_IT.md) · **简体中文**

EverTranslator 翻译其他 Android 应用屏幕上显示的文字。悬浮工具栏截取屏幕的一个区域，在设备本地识别文字，并将译文显示在当前应用上方的面板中。本项目是 [FireMaples/EverTranslator](https://github.com/firemaples/EverTranslator) 的一个分支，由 [@marodriguezd](https://github.com/marodriguezd) 维护；本分支的修改清单见 [NOTICE.md](NOTICE.md)。版本仅通过 GitHub Releases 发布。

**目录**：[下载与安装](#下载与安装) · [功能](#功能) · [系统要求与权限](#系统要求与权限) · [截图](#截图) · [从源码构建](#从源码构建) · [CI 与发布](#ci-与发布) · [支持](#支持) · [许可证与署名](#许可证与署名)

## 下载与安装

当前版本见[最新发布](https://github.com/marodriguezd/EverTranslator/releases/latest)。每个版本附带两个 APK：

- `EverTranslator-vX.Y.Z-dev-release.apk`：正式构建，安装这个。
- `EverTranslator-vX.Y.Z-dev-debug.apk`：调试构建，用于测试或排查问题。

Android 会要求为打开 APK 的浏览器或文件管理器授予“安装未知应用”权限。

覆盖旧版本安装：3.1.28 版将应用 ID 从上游的 `tw.firemaples.onscreenocr` 改为 `com.marodriguezd.evertranslator`（GitHub 发布的构建使用 `com.marodriguezd.evertranslator_debug`）。Android 会把新 ID 视为另一款应用，因此本分支会与上游构建并存安装，而不是覆盖更新。切换后请卸载旧构建。

## 功能

- 屏幕区域截取：在任意应用上方拖出一个矩形，框内的文字即被识别并翻译，无需切换应用。截取使用 MediaProjection；本应用不使用无障碍服务。
- 设备端 OCR：ML Kit Text Recognition 支持拉丁、中文、日文、韩文和天城文字体。其他文字使用 Tesseract，首次使用时从本项目自己的镜像 [evertranslator-tessdata](https://github.com/marodriguezd/evertranslator-tessdata) 下载每种语言的数据文件（约 2 至 60 MB）。
- 翻译提供方：Google ML Kit 在设备本地运行，按语言对下载模型。Microsoft Azure 和 MyMemory 为在线服务。也可以使用已安装的翻译应用（Google 翻译、Microsoft Translator、Papago、Yandex），另有仅 OCR 模式，只显示识别出的文字而不翻译。
- 悬浮工具栏：始终位于其他应用上方，位置行为、透明度和自动变暗可在设置中调整。
- 16 KB 页面大小：原生库已按使用 16 KB 内存页的 Android 设备对齐。

无广告、无遥测：本分支移除了上游项目的 AdMob 和 Firebase 集成，OCR 与 ML Kit 翻译都在设备本地运行。选择在线提供方（Azure 或 MyMemory）时，识别出的文字会发送到该提供方的服务进行翻译。

## 系统要求与权限

- Android 5.0（API 21）或更高版本。
- “在其他应用上层显示”权限，用于悬浮工具栏。
- 屏幕截取（MediaProjection），在工具栏启动时请求。
- 网络访问，仅供在线提供方以及下载翻译模型和 Tesseract 数据文件使用。

## 截图

<div align="center">

<img src="materials/PlayStore/device-2016-12-08-204259.jpg" width="240px" alt="截图 1" />
<img src="materials/PlayStore/device-2016-12-08-205120.jpg" width="240px" alt="截图 2" />
<img src="materials/PlayStore/device-2016-12-08-205741.jpg" width="240px" alt="截图 3" />
<img src="materials/PlayStore/screenshot_launch.png" width="240px" alt="截图 4" />
<img src="materials/PlayStore/screenshot_floating_bar.png" width="240px" alt="截图 5" />
<img src="materials/PlayStore/screenshot_ocr_region.png" width="240px" alt="截图 6" />
<img src="materials/PlayStore/screenshot_settings.png" width="240px" alt="截图 7" />

</div>

## 从源码构建

前置条件：JDK 17 和带平台 34 的 Android SDK。Gradle 8.3 由随附的 `./gradlew` wrapper 提供。

1. 克隆仓库：

   ```bash
   git clone https://github.com/marodriguezd/EverTranslator.git
   cd EverTranslator
   ```

2. 指定 SDK 路径。在项目根目录创建 `local.properties`（用 Android Studio 打开项目时会自动生成）：

   ```properties
   sdk.dir=/path/to/your/android-sdk
   ```

3. 构建调试 APK：

   ```bash
   ./gradlew clean assembleDevDebug
   ```

   输出：`main/build/outputs/apk/dev/debug/main-dev-debug.apk`

4. 构建正式 APK：

   ```bash
   ./gradlew assembleDevRelease
   ```

   输出：`main/build/outputs/apk/dev/release/main-dev-release.apk`

## CI 与发布

- 持续集成（`.github/workflows/ci.yml`）在向 `master` 的推送和拉取请求上运行 `./gauntlet.sh`：格式检查（ktlint）、将警告视为错误的 Android lint、单元测试套件以及本项目的护栏测试。
- 发布（`.github/workflows/release.yml`）由版本标签（`v*`）触发，也可通过 workflow dispatch 手动触发。该工作流构建 dev 调试版和正式版 APK 并附加到 GitHub Release。每个版本先以预发布形式发布；只有维护者在真机上测试通过后，才转为正式版本。
- 签名：发布密钥来自仓库机密 `KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS` 和 `KEY_PASSWORD`。如果缺少这些机密，工作流会为该次运行生成一个一次性密钥库。用不同密钥签名的构建无法相互覆盖更新，因此正式发布必须配置这些机密。

## 支持

错误报告和建议请提交到 [GitHub 问题跟踪](https://github.com/marodriguezd/EverTranslator/issues)。

## 许可证与署名

EverTranslator 采用 [GNU 通用公共许可证 v3.0](LICENSE)。

原项目为 FireMaples 的 EverTranslator（[firemaples/EverTranslator](https://github.com/firemaples/EverTranslator)）。本分支由 [@marodriguezd](https://github.com/marodriguezd) 维护。完整的法律声明和修改说明见 [NOTICE.md](NOTICE.md)。
