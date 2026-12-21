> **番茄极简计时器（Tomato）Android 浩科社区优化版 · `v2.0.1-haoke.4`（2026-12-21 修订）**
> **Tomato Android Haoke Community Edition · `v2.0.1-haoke.4` (Revised 2026-12-21)**
>
> 本仓库基于上游开源项目 [nsh07/Tomato](https://github.com/nsh07/Tomato)（原作者 Nishant Mishra，`v2.0.1`，GNU GPL-3.0）二次优化，继续完整遵循 **GNU General Public License v3.0** 协议开源发布。
>
> - **主要改动 / Highlights**：
>   - **Style D · 森林疗愈柔光（Botanical Sage & Soft Ceramic）全量界面与图标重设计**：配套 55.6% 安全区自适应矢量图标、浅色 / 深色 / AMOLED 纯黑主题、悬浮陶瓷表盘与胶囊导航、全部弹窗与 3 个桌面小组件统一材质；修复 Android `AppLanguageManager` 暗黑模式 `uiMode` 冻结及中文字重回退。
>   - **8 项离线效率功能 / 8 Offline Features**：按主题统计与筛选、`+5 分钟` 续时与提前完成、6 种离线环境白噪音合成器、连续达标（Streak）与每日目标庆祝、今日任务清单 + 一句话复盘笔记 + 手动补录、翻转专注传感器、UTF-8 BOM CSV 导出与 1080×1440 专注分享图、每日开钟提醒。
>   - **双语对齐与签名更新 / Bilingual & Signed Updates**：中英文严格匹配系统首选语言（263+ 双语词条，支持应用内切换）；内置浩科官方 Android v1 Ed25519 签名更新客户端（基于 `algorithm + base64 payload` 原字节验签、单调 `revision` 防回滚、`minSdk`/`ABI` 兼容性校验、24 小时稍后提醒与忽略版本持久化，仅跳转 `https://haoke.org` 官方详情页）。
> - **系统要求 / Requirements**：Android 8.0（API 26）及以上（支持 `arm64-v8a` / `armeabi-v7a` / `x86` / `x86_64`）。
> - **正式安装包公开下载入口 / Official Release Download**：[番茄极简计时器 — 浩科工具站详情页](https://www.haoke.org/software/4acc0f0a8c5eb0d0)
> - **免责声明 / Disclaimer**：本修改版本按「现状（AS IS）」提供，不附带任何明示或暗示担保，详见根目录 `LICENSE`。

---

<div align="center">
  <img src="fastlane/metadata/android/en-US/images/featureGraphic.png">

## About

Tomato is a minimalist Pomodoro timer for Android based on Material 3 Expressive.

</div>

<div align="center">

<a href="https://hosted.weblate.org/engage/tomato/?utm_source=widget">
  <img src="https://img.shields.io/weblate/progress/tomato?logo=weblate&labelColor=1a1a1a&color=2ecba9">
</a>
<a href="https://github.com/nsh07/tomato/releases/latest">
  <img src="https://img.shields.io/github/v/release/nsh07/tomato?logo=github&labelColor=1a1a1a">
</a>
<a href="https://f-droid.org/packages/org.nsh07.pomodoro">
  <img src="https://img.shields.io/f-droid/v/org.nsh07.pomodoro?logo=f-droid&labelColor=1a1a1a">
</a>
<a href="https://github.com/nsh07/tomato/blob/main/LICENSE">
  <img src="https://img.shields.io/github/license/nsh07/tomato?logo=gnu&color=blue&labelColor=1a1a1a">
</a>
<a href="https://discord.gg/MHhBQcxHu6">
  <img src=https://img.shields.io/discord/1455603400254292196?logo=discord&label=Discord&labelColor=1a1a1a&color=5865F2>
</a>

<p>
  <a href="https://play.google.com/store/apps/details?id=org.nsh07.pomodoro">
    <img src=".github/repo_photos/googleplay.png" width="200">
  </a>
  <a href="https://f-droid.org/packages/org.nsh07.pomodoro">
      <img src="https://f-droid.org/badge/get-it-on.png" width="200">
  </a>
  <a href="https://apt.izzysoft.de/fdroid/index/apk/org.nsh07.pomodoro">
    <img src="https://gitlab.com/IzzyOnDroid/repo/-/raw/master/assets/IzzyOnDroid.png" width="200">
  </a>
</p>
<p>
  <a href="https://hosted.weblate.org/engage/tomato/">
    <img src="https://hosted.weblate.org/widget/tomato/287x66-black.png" alt="Translation status" />
  </a>
</p>

<br/>

> *"It just might be the best looking timer app that I've ever seen"*

\- [*HowToMen* on YouTube](https://www.youtube.com/watch?v=iwvHk4SUrMQ&t=280s)

<br/>

> *"... an app to support this habit helps me stay focused and get things done. Currently, that app
is Tomato."*

\- [*Android
Authority*](https://www.androidauthority.com/best-new-android-apps-october-2025-3602966/)

<br/>

</div>

## Screenshots

<p align="center" width="100%">
<img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="25%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="25%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="25%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="25%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="25%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="25%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.png" width="25%"><img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8.png" width="25%">
</p>

### Features

- Minimalist UI based on the latest Material 3 Expressive guidelines
- Detailed statistics of work/study times in an easy to understand manner
    - Stats for the current day visible at a glance
    - Stats for the last week and last month shown in an easy to read, clean graph
    - Additional stats for last week and month showing at what time of the day you're the most
      productive
- Customizable timer parameters
- Support for Now Bar/Live Updates on Android 16 and later

## Translation

This project is [available on Hosted Weblate](https://hosted.weblate.org/engage/tomato/) for
translation.

You can contribute to this project even if you are not a developer by helping in
translating this project into languages you know.

<a href="https://hosted.weblate.org/engage/tomato/">
<img src="https://hosted.weblate.org/widget/tomato/horizontal-auto.svg" alt="Translation status" />
</a>

## Download

- **Google Play Store** (recommended): Tomato is available on the Google Play Store.
  [You can download it through this link](https://play.google.com/store/apps/details?id=org.nsh07.pomodoro).
- **F-Droid** (recommended): Tomato is available on the official F-Droid repository. Simply open
  your preferred F-Droid app and search for Tomato. Updates on F-Droid are generally a week late. To
  get faster updates, you can install it through
  the [IzzyOnDroid repository](https://apt.izzysoft.de/fdroid/).
- **GitHub releases**: Alternatively, you can manually download and install APKs from
  the [Releases](https://github.com/nsh07/Tomato/releases/latest) section of this repo (This method
  is not recommended, use Google Play/F-Droid instead).

> [!TIP]
> To [verify](https://developer.android.com/studio/command-line/apksigner#usage-verify) the APK
> downloaded from GitHub, use the following signing certificate fingerprints:
> ```
>   SHA1: B1:4E:17:93:11:E8:DB:D5:35:EF:8D:E9:FB:8F:FF:08:F8:EC:65:08
> SHA256: 07:BE:F3:05:81:BA:EE:8F:45:EC:93:E4:7E:E6:8E:F2:08:74:E5:0E:F5:70:9C:78:B2:EE:67:AC:86:BE:4C:3D
> ```
> The SHA256 and MD5 hashes of the individual APK files are also available in the `checksum.txt`
> file for each release.

## Donate

You can support Tomato's development
through [my GitHub Sponsors page](https://github.com/sponsors/nsh07)
or [my BuyMeACoffee page](https://coff.ee/nsh07):

<a href="https://github.com/sponsors/nsh07">
  <img src=".github/repo_photos/sponsors.png" width="128px">
</a>
<a href="https://coff.ee/nsh07">
  <img src=".github/repo_photos/bmc_qr.png" width="128px">
</a>

### Members and Sponsors

- Shun Min Chang ([@jack24254029](https://github.com/jack24254029) on GitHub)
- Chinedu Oji (on BuyMeACoffee)
- Zach Alden (on BuyMeACoffee)

## Special Thanks

Many thanks to Dimu ([@pdimu](https://github.com/pdimu) on GitHub) for helping design multiple features starting with version 2.0.

This app was made possible by these awesome libraries:

### All platforms

- [FileKit](https://filekit.mintlify.app/introduction) - Cross-platform file operations for Kotlin
  Multiplatform
- [MaterialKolor](https://github.com/jordond/materialkolor) - Dynamic Material 3 color schemes
- [Room](https://developer.android.com/jetpack/androidx/releases/room) - SQLite Database
- [Vico](https://guide.vico.patrykandpatrick.com/) - Powerful and extensible multiplatform chart
  library

### Desktop

- [ComposeNativeTray](https://github.com/kdroidFilter/ComposeNativeTray) - System tray applications
  with native support for Mac, Linux and Windows
- [Java Audio Stack](https://github.com/bowbahdoe/java-audio-stack) - Repackaged and modularized
  com.googlecode.soundlibs libraries

### Fonts

- [Google Sans Flex](https://fonts.google.com/specimen/Google+Sans+Flex) by
  Google<br/><img src=".github/repo_photos/google-sans-flex.jpg" width="400">

## Star History

Please give this repo a star if you liked my work

[![Star History Chart](https://app.repohistory.com/api/svg?repo=nsh07/Tomato&type=Date&background=F9FAEF&color=4C662B)](https://app.repohistory.com/star-history)
