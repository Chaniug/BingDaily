# .ai 项目记忆与接力文档

本目录用于跨会话开发接力，按「记忆 / 文档 / 接力」分篇分章节维护，单文件保持短小。

## 目录索引

| 篇 | 文件 | 内容 |
| :--- | :--- | :--- |
| 记忆 | [01-memory/environment.md](01-memory/environment.md) | 开发环境、GitHub 网络与凭证位置（不含明文密钥） |
| 记忆 | [01-memory/conventions.md](01-memory/conventions.md) | 项目约束与工作流约定 |
| 文档 | [02-docs/architecture.md](02-docs/architecture.md) | 模块结构、关键接口与扩展点 |
| 文档 | [02-docs/data-sources.md](02-docs/data-sources.md) | 图源实测数据、分类设计与版权 |
| 文档 | [02-docs/scheduling.md](02-docs/scheduling.md) | 定时调度与离线补偿机制 |
| 接力 | [03-handoff/latest.md](03-handoff/latest.md) | 当前进度与待办 |
| 接力 | [03-handoff/changelog.md](03-handoff/changelog.md) | 接力历史记录 |

## 阅读顺序

新会话开始：先读 `03-handoff/latest.md`，再按需读 `01-memory/conventions.md` 与对应 `02-docs/` 文档。
每次推送后：更新 `03-handoff/latest.md` 与 `03-handoff/changelog.md`。

> **安全约定**：严禁在 `.ai` 或任何被 Git 跟踪的文件中写入明文私钥、Token 或密码。
