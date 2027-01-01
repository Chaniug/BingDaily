# 环境与凭证记忆

## 1. 仓库地址与分支

- SSH：`git@github.com:Chaniug/BingDaily.git`
- 本地路径：`/workspace/BingDaily`
- 开发分支：`main`；`rele` 为独立 release 分支，**未经明确指示不得合入**。

## 2. GitHub 网络配置（已永久化）

沙箱默认 DNS 会把 `github.com` 解析到不可达地址，已固定为 GitHub 官方 IP：

- IP：`140.82.114.4`（实测 22 / 443 均通，主机密钥与 GitHub 官方 `meta` 指纹一致）
- 写入位置：`/etc/hosts` 与 `/root/.user_hosts`（重启后从后者恢复）
- 若未来 SSH 不通，可尝试 CDN 加速地址拉取

## 3. 凭证位置（禁止明文入库）

| 项 | 位置 |
| :--- | :--- |
| SSH 私钥 / 公钥 | `/root/.ssh/id_ed25519`（0600）、`id_ed25519.pub` |
| SSH 配置 | `/root/.ssh/config`、`/root/.ssh/known_hosts` |
| Token 环境变量 | `/root/.config/bingdaily/github.env`（0600），挂接 bash/zsh 启动文件 |
| `gh` CLI 登录 | `/root/.config/gh/hosts.yml`（账号 `Chaniug`） |
| Git 提交身份 | 仓库本地配置 `Chaniug <chaniug@vip.qq.com>` |

## 4. 本地构建能力

- 沙箱有 JDK 20，**无 Android SDK**，本地不能完整编译 APK。
- 本地可做静态检查、纯 JVM 逻辑核对；编译、单测、Lint 与出包全部交给 GitHub Actions。
