# 接力历史记录

## 2027-01-01 · v1.2.0 出包完成

- CI 修复两轮：先解决 `CatalogEntry` 可见性、`CacheStore` 包名、`applyFromBytes` 签名；再清理单元测试中的旧 import。`a0aa72a` 三项 CI 全绿。
- 推送 `v1.2.0` tag，`release.yml` 自动跑单测、构建签名 APK 并发布 GitHub Release：`BingDaily-v1.2.0.apk`（16.69 MB，SHA-256 `419e1c91…3f6`）。
- 更新本目录记忆、文档与接力状态。

## 2027-01-01 · 多图源与离线补偿修复（v1.2.0）

- 用户反馈「00:15 断网、7 点联网后壁纸没换好」，定位为离线缓存写入 `lastAppliedDate` 堵死联网补换；修复并补回归测试。
- 用户要求新增「中国区可用、免费、速度快」的图源，且「每日必应壁纸保持完整分类，其他才做细节分类」。完成国内网络实测后确定必应中国区 + NASA APOD + Unsplash 精选三源。
- 抽象统一数据模型与图源接口，完成 UI、设置、文案、版权声明与文档更新。
- 首次 CI 发现 3 处 Kotlin 编译错误（`CatalogEntry` 可见性、`CacheStore` 包名 import、`applyFromBytes` 接口签名），已修复待复验。
- 新建 `.ai/` 分篇文档体系。

## 2027-01-01 · 环境与拉取

- 保存 SSH 私钥与 Token 至开发环境（不入库），GitHub IP `140.82.114.4` 写入 `/etc/hosts` 与 `/root/.user_hosts` 永久生效，SSH 认证通过。
- 克隆仓库至 `/workspace/BingDaily`，分支 `main`；同步至 `v1.1.0`。
- 梳理 Android 壁纸权限与 Shizuku 能力边界：Shizuku 适合一次性写系统白名单，不适合参与每日换壁纸链路。
