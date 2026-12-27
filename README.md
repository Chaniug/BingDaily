# BingDaily（必应每日竖屏壁纸）

[English](README_EN.md) | 简体中文

一个轻量、干净、纯静态壁纸模式的 Android 开源小工具：**每天自动从必应获取官方原生竖屏精选壁纸**并设置到桌面/锁屏。

- **代码协议**：MIT License（无广告、无统计、无追踪 SDK、零第三方内嵌网页）
- **最低系统**：Android 8.0（minSdk 26），覆盖几乎所有在用手机
- **UI 技术栈**：Kotlin + Jetpack Compose Material 3（支持 Android 12+ Material You 动态取色主题）

## 为什么它能拿到「真竖屏」必应壁纸？

必应主页壁纸广为人知的接口默认只返回横屏图（1920x1080），直接拿来当手机壁纸会被裁得面目全非。本项目在实现前对接口做了实际抓包验证，结论如下：

1. **元数据接口**：`https://cn.bing.com/HPImageArchive.aspx?format=js&idx=0&n=8`
   - 单页 `n` 最大返回 8 条；传 `idx=8&n=8` 可以继续翻第 9~16 天。本项目把两页合并去重，提供**最近 16 天图库**。
2. **官方原生竖版后缀**：把返回的 `urlbase`（例如 `/th?id=OHR.GreenlandAurora_ZH-CN4310467098`）直接拼上 `_1080x1920.jpg`：
   - 实测最近 **16 天 16/16 全部返回 1080×1920**（三个参数组合批量验证 **24/24 命中**）。
   - 它不是把横图暴力截一条，而是必应专门给移动端准备的**原生竖构图**版本（天空、主体、水面层次完整）。
   - 更高清的原生竖版后缀（如 `_1440x2560`、`_2160x3840`）实测不存在，因此官方竖版上限为 1080×1920。
3. **地区参数避坑**：实测在当前国内网络环境下，`mkt` / `cc` 甚至语言 Cookie 都不会改变下发的地区（固定下发中国区图）。所以本应用**不做假的“地区切换”开关**，直接固定用国内直连最快的 `cn.bing.com`（图片 host 在代码中支持注入，方便二次开发）。
4. **细长屏像素级适配**：官方竖版是 16:9（1080×1920），而现代手机多是 19.5:9 / 20:9（如 1080×2400）。本应用读取设备真实物理像素，按 `CropCalculator` 计算中心裁切框后精确缩放，**不拉伸、不留黑边**，并支持调整竖向构图重心（偏上保留天空 / 居中 / 偏下保留前景）。
5. **双重回退兜底**：
   - 线上兜底：若某日原生竖版意外 404，自动回退下载 `_UHD.jpg`（4K 横图）按屏幕比例居中裁切。
   - 断网兜底：已下载过的原图会缓存在私有目录（上限 40 张自动清理），断网或必应接口波动时也能正常换壁纸。

## 功能特性

- **静态壁纸模式**（非 Live Wallpaper 常驻引擎）：通过 `WallpaperManager.setStream` 直接写入系统壁纸，**Material You 壁纸取色原生自动跟随**，无动态壁纸常驻耗电。
- **应用位置可选**：桌面与锁屏（默认）/ 仅桌面 / 仅锁屏。部分国产 ROM 可能限制第三方修改锁屏壁纸，可切到「仅桌面」规避。
- **每日自动更换 + 日期补偿**：
  - WorkManager 周期任务对齐你每天指定的时间（默认 07:00，可选精确时间，而非模糊的相对间隔）。
  - 内置**日期补偿机制**（`lastAppliedDate` 判重）：如果因为关机、飞行模式或国产 ROM 后台限制错过了早上 7 点，打开 App 时会自动检测「今天还没换且已过设定时间」并立即补换。
  - 同一天内一旦已经换过壁纸（无论是自动任务换的还是你手动点的「设为壁纸」），后续自动任务当天会直接跳过，不会反复覆盖或闪烁。
- **最近 16 天画廊**：横滑切换预览，点一下选中再点「设为壁纸」，不担心误触换桌面。
- **随机换一张**：手动点「随机换一张」从最近 16 天挑一张（自动排除当前正在用的那张）；也可在设置中开启「从最近 16 天随机换」作为每日策略。
- **克制的微动效**：缩略图选中态只有颜色过渡与 0.94 → 1.0 的轻微缩放，没有花哨动效。

## 权限说明（极其精简）

App 自身只声明 3 个权限：

| 权限 | 用途 |
|---|---|
| `INTERNET` | 请求必应元数据与下载壁纸原图 |
| `ACCESS_NETWORK_STATE` | 配合 WorkManager 判断网络连接与「仅 Wi-Fi 下载」约束 |
| `SET_WALLPAPER` | 调用系统接口设置桌面/锁屏静态壁纸 |

> 注：经 APK 合并清单实测，WorkManager 与 AndroidX 会自动追加合并 `RECEIVE_BOOT_COMPLETED`（重启后恢复定时任务）、`WAKE_LOCK`、`FOREGROUND_SERVICE` 及一个应用私有的动态广播签名权限（`DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`）。日常换壁纸在几秒内完成，走普通后台执行，不会挂常驻前台通知。本应用**不需要任何相册/存储读取权限**，图片只存在应用私有目录中。

## 下载与安装

- **直接体验**：从 Releases 下载 `BingDaily-vX.Y.Z.apk` 安装即可。
- **自行构建**：见下方构建命令，Windows PowerShell 使用 `.\gradlew.bat`，macOS/Linux 使用 `./gradlew`。
- **覆盖安装签名提示**：GitHub Release 在未配置正式签名 secrets 时默认用调试证书签名；如果你先用这份 APK 安装、之后又想换成本机 Android Studio 直接编译的 Debug 包覆盖，若提示「签名不一致」，先卸载旧版再安装即可（App 不存重要数据，设置项重装后重选一次即可）。

## 本地构建（门禁建议分开单跑）

环境要求：**JDK 17**、Android SDK Platform 35（本地 `local.properties` 配置 `sdk.dir` 或设置环境变量 `ANDROID_HOME`）。

```bash
# 1. 编译打包 Debug APK
./gradlew :app:assembleDebug

# 2. 单元测试（解析、回退下载 MockWebServer、裁切算法、调度与补偿算法）
./gradlew :app:testDebugUnitTest

# 3. Lint 静态检查
./gradlew :app:lintDebug
```

国内网络拉取 Google / Maven Central 依赖较慢时，可在**本机全局** `~/.gradle/init.d/mirror.gradle` 中配置阿里云镜像。本工程开启了 `RepositoriesMode.FAIL_ON_PROJECT_REPOS`，因此镜像脚本必须写在 `settingsEvaluated` 里注入（不要写 `allprojects { repositories }`，否则会触发该限制导致构建失败）：

```groovy
settingsEvaluated { settings ->
    settings.pluginManagement.repositories {
        maven { url 'https://maven.aliyun.com/repository/gradle-plugin' }
        maven { url 'https://maven.aliyun.com/repository/google' }
        maven { url 'https://maven.aliyun.com/repository/public' }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    settings.dependencyResolutionManagement.repositories {
        maven { url 'https://maven.aliyun.com/repository/google' }
        maven { url 'https://maven.aliyun.com/repository/public' }
        google()
        mavenCentral()
    }
}
```

## GitHub Actions 自动构建与发版

仓库内置两条独立 Workflow：

- `.github/workflows/ci.yml`：push / PR 触发，拆分为 `assembleDebug`、`testDebugUnitTest`、`lintDebug` 三个独立 Job 并行运行。
- `.github/workflows/release.yml`（名为 **Build APK / Release**）：支持**两种触发方式**：
  1. **手动构建安装包**：在 GitHub 仓库 **Actions** 页面选择 `Build APK / Release` → 点击 **Run workflow**。跑完后在该次运行详情页底部的 **Artifacts** 区域即可下载 `BingDaily-<分支名>.zip`（解压就是可直装 APK）。
  2. **打 tag 正式发版**：推送 `v*` 格式的 tag（如 `v1.0.0`）→ 自动跑单元测试 → 打包 APK → 除了上传到 Artifacts，还会用官方 `gh` CLI 自动创建 **GitHub Release** 并上传 APK（长期有效、免登录即可下载）。

**配置正式签名（可选但推荐）**：

如果不配任何 secrets，Release 工作流也会用 Debug 签名打包 `release` APK（**可直接安装使用**，方便个人自用）。如果要长期稳定覆盖升级（避免换签名冲突），建议配置以下 4 个仓库 Secrets：

1. 本地生成 keystore（妥善保存，千万别丢）：
   ```bash
   keytool -genkeypair -v -keystore bingdaily-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias bingdaily
   ```
2. 把 keystore 转成 Base64：
   - macOS/Linux：`base64 -w 0 bingdaily-release.jks`（macOS 用 `base64 -i bingdaily-release.jks`）
   - PowerShell：`[Convert]::ToBase64String([IO.File]::ReadAllBytes("bingdaily-release.jks"))`
3. 在 GitHub 仓库 **Settings → Secrets and variables → Actions** 添加：
   - `KEYSTORE_BASE64`：上面输出的 Base64 字符串
   - `KEYSTORE_PASSWORD`：keystore 密码
   - `KEY_ALIAS`：`bingdaily`
   - `KEY_PASSWORD`：key 密码

之后执行 `git tag v1.0.0 && git push origin v1.0.0` 即可自动发版。本地打签名包也可以直接设置环境变量 `BINGDAILY_KEYSTORE_PATH`、`BINGDAILY_KEYSTORE_PASSWORD`、`BINGDAILY_KEY_ALIAS`、`BINGDAILY_KEY_PASSWORD` 后运行 `./gradlew :app:assembleRelease`。

## 自定义包名 / 仓库地址

- 默认 `applicationId` 与 `namespace` 为 `io.github.chaniug.bingdaily`。如果推到你自己的账号，建议在 `app/build.gradle.kts` 中修改 `namespace` 和 `applicationId`（保持 `namespace` 与 Kotlin 源码 `package` 一致，或全局替换目录名）。
- LICENSE 中的版权人默认写的是 `Chaniug`，可按需修改。

## 国产 ROM 使用建议

国产系统（澎湃 OS / MIUI、ColorOS、OriginOS 等）默认会限制后台定时任务，建议安装后：
1. 系统应用管理中找到「必应每日壁纸」→ 开启**自启动**。
2. 省电策略设为**无限制**（或在最近任务卡片上锁）。

即便不设置上述选项，App 的「日期补偿」机制也能保证你每天第一次打开它时补换上新图。

## 版权声明

- 本仓库**代码**以 [MIT License](LICENSE) 开源。
- 壁纸图片来源于 Microsoft Bing 每日精选，**图片版权归微软及对应摄影师所有，不适用 MIT 协议**，仅供个人桌面与锁屏使用，请勿二次分发或商用。
- 本仓库与构建产物**不内置任何 Bing 壁纸图片文件**（App 图标为代码绘制的矢量图形）。
- 本项目为非官方个人开源作品，与 Microsoft 无隶属或背书关系。
