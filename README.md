<p align="center">
  <img src="docs/banner.png" alt="BingDaily - 必应每日竖屏壁纸" width="860" />
</p>

<p align="center">
  <a href="https://github.com/Chaniug/BingDaily/actions/workflows/ci.yml"><img src="https://github.com/Chaniug/BingDaily/actions/workflows/ci.yml/badge.svg" alt="CI" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="License: MIT" /></a>
  <a href="https://developer.android.com"><img src="https://img.shields.io/badge/Platform-Android%208.0%2B-brightgreen.svg" alt="Platform: Android 8.0+" /></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/UI-Jetpack%20Compose-7F52FF.svg" alt="Jetpack Compose" /></a>
  <a href="https://github.com/Chaniug/BingDaily/releases"><img src="https://img.shields.io/github/v/release/Chaniug/BingDaily?label=Release&color=0284C7" alt="Release" /></a>
</p>

<p align="center">
  <b>简体中文</b> · <a href="README_EN.md">English</a>
</p>

<p align="center">
  一款<b>克制、省电、颜值在线</b>的开源安卓壁纸工具：每天自动换上必应官方<b>原生竖屏</b>精选壁纸，也可切换 NASA 天文与 Unsplash 精选摄影。<br/>
  免 Key 国内直连 · 默认只换桌面不破坏锁屏 · 平时零后台驻留与轮询 · 无广告、无统计、无追踪
</p>

<p align="center">
  <a href="https://github.com/Chaniug/BingDaily/releases/latest"><img src="https://img.shields.io/badge/下载最新%20APK-GitHub%20Releases-1f883d?style=for-the-badge&logo=android&logoColor=white" alt="下载最新 APK" /></a>
</p>

## ✨ 界面预览

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/today.jpg" alt="今日精选界面" width="260" /><br/>
      <sub><b>今日精选 · 官方原生竖屏直出</b><br/>中文标题、随机换一张、一键回到今日最新</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/settings.jpg" alt="设置界面" width="260" /><br/>
      <sub><b>设置 · 默认只换桌面</b><br/>Material You 动态取色，精确闹钟与电池白名单引导</sub>
    </td>
  </tr>
</table>

## 🌟 核心亮点

| 特性 | 说明 |
| :--- | :--- |
| 📱 **原生真竖屏壁纸** | 直接拉取必应 `_1080x1920.jpg` 官方竖版构图，不暴力裁横图；按设备真实物理像素精确适配细长屏，不拉伸、不留黑边 |
| ⏰ **到点静默换新** | 采用精确闹钟唤醒并在系统唤醒窗口内直接完成下载与换壁纸，平时**零后台进程、零周期轮询**，无铃声无通知打扰 |
| 🖼️ **默认只换桌面** | 默认仅更新桌面壁纸，不覆盖你精心设置的锁屏（也可手动选「桌面与锁屏」或「仅锁屏」） |
| 🌏 **中文精选内容** | 接口锁定 `mkt=zh-CN`，稳定返回中国区中文标题、版权说明与 `ZH-CN` 每日竖版图，国内 `cn.bing.com` 直连 |
| 🛰️ **多图源与分类** | 免 Key、国内直连的「每日必应壁纸 / NASA 天文 / Unsplash 摄影」三源；**每日必应壁纸保持完整分类**，NASA 与 Unsplash 提供星云、行星、山川、城市等细节分类，自动更换跟随当前选择 |
| 🖼️ **16 天画廊 + 一键回今日** | 合并最近 16 天精选图库横滑预览；换过旧图后点一下「回到今日最新壁纸」即可立即切回当前图源最新一张 |
| 🔒 **隐私与轻量** | MIT 开源、不申请任何相册/存储读取权限、静态壁纸写入（支持 Material You 自动取色），断网也能用缓存换图 |

## ⬇️ 下载与安装

1. 前往 [**Releases 页面**](https://github.com/Chaniug/BingDaily/releases/latest) 下载最新的 `BingDaily-vX.Y.Z.apk` 并安装。
2. **签名与覆盖升级**：配置了正式签名 Secrets 后，Release 构建使用同一正式证书签名，后续版本可直接覆盖安装。若跨来源混装（例如把官方 Release 包换成自己电脑编译的 Debug 签名包），签名不同会被系统拦截，需先卸载旧版再安装。
3. 系统要求：Android 8.0（API 26）及以上。

<details>
<summary><b>📚 为什么能拿到「原生真竖屏」？（接口实测依据）</b></summary>

必应网页版常用接口默认下发的是横屏图（`1920×1080`），直接设为手机壁纸会被迫拉伸或大幅裁切。本应用实测验证的结论：

1. **元数据接口**：`https://cn.bing.com/HPImageArchive.aspx?format=js&idx=0&n=8&mkt=zh-CN&setlang=zh-Hans`
   - 单页 `n` 上限为 8；额外请求 `idx=8&n=8` 可再取第 9~16 天，两页合并去重即得最近 16 天图库。
   - 显式携带 `mkt=zh-CN&setlang=zh-Hans`，确保不受网络出口地区或系统语言漂移影响，稳定下发中文文案与 `ZH-CN` 图片。
2. **官方原生竖版后缀**：把返回的 `urlbase`（如 `/th?id=OHR.xxx_ZH-CNxxxx`）直接拼接 `_1080x1920.jpg`，即可拿到必应官方专为移动端构图的原生竖版图（更高清竖版后缀如 `_1440x2560` 经实测不存在）。
3. **双重回退兜底**：
   - 线上兜底：若某日竖版意外 404，自动回退 `_UHD.jpg` 高清原图按比例本地裁切。
   - 离线兜底：下载过的原图缓存在应用私有目录（上限 40 张自动清理），断网时也能用缓存图换新。

</details>

<details>
<summary><b>🔐 极简权限说明与国产 ROM（荣耀 / 华为 / 小米等）定时指南</b></summary>

App 自身仅声明 5 个权限：

| 权限 | 用途 |
| :--- | :--- |
| `INTERNET` | 请求各图源元数据与下载壁纸原图 |
| `ACCESS_NETWORK_STATE` | 判断网络状态与执行「仅 Wi-Fi 下载」约束 |
| `SET_WALLPAPER` | 调用系统接口设置静态壁纸（normal 级，安装自动授予） |
| `SCHEDULE_EXACT_ALARM` | 每天按设定时间准点唤醒换壁纸（未授予时自动降级唤醒，不闪退） |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | 设置页一键请求加入电池优化白名单 |

> WorkManager 与 AndroidX 会自动合并 `RECEIVE_BOOT_COMPLETED`（开机恢复闹钟）等系统组件权限；日常换壁纸在几秒内完成，**不挂常驻前台通知**。

**⚠️ 国产 ROM 用户实测建议（尤其荣耀 MagicOS）：**

部分厂商（如荣耀）系统「应用启动管理」默认为「自动管理」，会在退后台后**强行停止（Force Stop）**应用并注销已排的闹钟——即使开了电池白名单和精确闹钟权限也防不住。想让后台到点稳定触发：

1. 打开系统的**「应用启动管理」**（或手机管家 → 应用启动管理），找到「必应每日壁纸」；
2. 将其从「自动管理」切换为**「手动管理」**，勾选**「允许自启动」**和**「允许后台活动」**即可（无需开关联启动）；
3. 在 App「设置」页开启**精确闹钟权限**和**电池优化无限制**（点卡片按钮一键跳转）。

**使用小贴士**：完成上述设置后，日常从最近任务**上滑清掉后台不影响定时**（到点闹钟会自己冷启动拉起应用，更省内存）；但**请避免在系统应用详情页手动点「强行停止」按钮**——系统强停会注销闹钟，需手动打开一次 App 才会恢复。

</details>

<details>
<summary><b>🛠️ 本地构建（JDK 17 ~ 25，SDK Platform 37）</b></summary>

技术栈：Kotlin 2.5.0 · AGP 9.5.3 · Gradle 9.9.4 · Jetpack Compose (Material 3) · DataStore · Coil · OkHttp。

环境要求：**JDK 17 / 21**（CI 使用 JDK 17，本地 JDK 25 亦实测通过），Android SDK **Platform 37**。请在 `local.properties` 配置 `sdk.dir` 或设置环境变量 `ANDROID_HOME`。

```bash
# Windows PowerShell 请用 .\gradlew.bat，macOS / Linux 用 ./gradlew
./gradlew :app:assembleDebug        # 构建 Debug APK
./gradlew :app:testDebugUnitTest    # 运行单元测试
./gradlew :app:lintDebug            # 运行 Lint 检查
```

**国内依赖拉取加速**：工程开启了 `RepositoriesMode.FAIL_ON_PROJECT_REPOS`，阿里云镜像请写在**本机全局** `~/.gradle/init.d/mirror.gradle` 的 `settingsEvaluated` 中注入：

```groovy
settingsEvaluated { settings ->
    settings.pluginManagement.repositories {
        maven { url 'https://maven.aliyun.com/repository/gradle-plugin' }
        maven { url 'https://maven.aliyun.com/repository/google' }
        maven { url 'https://maven.aliyun.com/repository/public' }
    }
    settings.dependencyResolutionManagement.repositories {
        maven { url 'https://maven.aliyun.com/repository/google' }
        maven { url 'https://maven.aliyun.com/repository/public' }
    }
}
```

</details>

<details>
<summary><b>⚙️ GitHub Actions 自动构建、正式签名与二次开发</b></summary>

**自动构建与发版**：

- `ci.yml`：push / PR 到 `main`、`dev` 自动并行运行 `assembleDebug`、`testDebugUnitTest`、`lintDebug` 三项检查。
- `release.yml`（Build APK / Release）支持两种方式：
  - **手动构建**：Actions → Build APK / Release → Run workflow，运行完成后在详情页底部下载 Artifact zip（解压即可安装）。
  - **打 tag 正式发版**：推送 `v*` 标签（如 `git tag v1.1.0 && git push origin v1.1.0`）→ 自动跑单测、用正式密钥签名，并自动创建 GitHub Release（附带更新亮点、安装提示、APK 文件大小与 SHA-256 校验值）。

**配置正式签名（仓库已配置时可跳过）**：

在 GitHub 仓库 **Settings → Secrets and variables → Actions** 配置以下 4 个 Secrets（不配时会退回 Debug 签名以便安装）：

| Secret 名称 | 内容 |
| :--- | :--- |
| `KEYSTORE_BASE64` | `.jks` 文件的 Base64 编码（PowerShell：`[Convert]::ToBase64String([IO.File]::ReadAllBytes("bingdaily-release.jks"))`） |
| `KEYSTORE_PASSWORD` | 密钥库密码 |
| `KEY_ALIAS` | 密钥别名（如 `bingdaily`） |
| `KEY_PASSWORD` | 密钥密码 |

本地打正式签名包也可直接设置环境变量后执行 `./gradlew :app:assembleRelease`：`BINGDAILY_KEYSTORE_PATH`、`BINGDAILY_KEYSTORE_PASSWORD`、`BINGDAILY_KEY_ALIAS`、`BINGDAILY_KEY_PASSWORD`（未设置时 release 默认使用 debug 签名）。

**二次开发自定义**：默认 `applicationId` 与 `namespace` 为 `io.github.chaniug.bingdaily`，二次分发建议修改为你的包名（修改 `app/build.gradle.kts` 并保持 Kotlin 目录包名同步）。

</details>

## 📜 版权与许可

- 本仓库**代码**基于 [MIT License](LICENSE) 开源，附加声明见 [NOTICE](NOTICE)。
- **壁纸图片版权归各图源及对应摄影师所有**（Microsoft Bing、NASA APOD 署名摄影师、Unsplash 摄影社区），不适用 MIT 协议，仅供个人壁纸使用；详见 [NOTICE](NOTICE)。本仓库与安装包均不内置任何壁纸图片文件。
- 本项目为非官方个人开源作品，与 Microsoft 无隶属或背书关系。

<p align="center"><sub>如果这个小工具帮你每天省下挑壁纸的时间，欢迎点一颗 ⭐ Star 支持一下！</sub></p>
