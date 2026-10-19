---
type: project
scope: meta
priority: reference
---
# Project — Base 项目元信息

本文件属于主管层，描述 Base 的聚合结构、技术版本和与其他单元的关系。它不属于任何业务单元的本地 `rules/`，单元技能不得复制它。

## 模块关系

| 模块 | 职责 |
|---|---|
| `common/ddd` | DDD 分层基座 |
| `common/core` | 技术中间件 |
| `biz` | 业务服务域 |
| `Plugin` | 插件扩展域，独立 Git 仓 |
| `building-scm` | 入口 starter 与技能安装器 |

## 项目间关联

- Base 被 `building-scm`、`building-mmt` 依赖组装。
- `Plugin` 通过公开契约依赖 Base，不直接侵入 Base infrastructure。
- 具体单元能力、红线、问题和代码关系分别以该单元的 `SKILL.md`、`rules/`、CodeGraph 为准。
