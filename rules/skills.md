---
type: project-skill-map
scope: Base
priority: high
---
# Base Skills — 主管层施工路由

本文件是主管层路由协议，不是业务规则。它负责识别目标单元、指定应加载的单元技能、约束跨单元交接和统一验收。每个 Maven 子项目只关注自身的 `SKILL.md` 与本地 `rules/` 三文件；不要在子项目复制本文件或 `Project.md`。运行 `building-scm/scripts/install-skills.ps1` 可安装 Base、Plugin 子项目技能到本机 Codex/Claude Code。

## 路径路由

| 目标路径 | 施工类型 | 必读内容 |
|---|---|---|
| `biz/biz-*` | 业务服务域 | 目标 `SKILL.md`、目标 `rules/` 三文件、`ddd-architecture`、`java-architecture` |
| `Plugin/plugin-*` | 插件扩展域 | 目标 `SKILL.md`、目标 `rules/` 三文件、插件契约与依赖方向 |
| `common/ddd/**` | DDD 通用基座 | 统一读取 `common/ddd/SKILL.md`、`common/ddd/rules/` 三文件、DDD/Java skill |
| `common/core/core-*` | 技术中间件 | 目标 `SKILL.md`、目标 `rules/` 三文件、Java skill；不得反向依赖 DDD |

## 通用施工顺序

1. 识别目标单元、调用方、跨单元边界和 Git 状态。
2. 读取主管层适用规则、目标单元 `SKILL.md` 和本地三份 `rules/`；先检查并同步 CodeGraph 索引。
3. 先写/更新需求与验收，再改代码；跨 biz 调用先设计 `domain/adapt/api` port，infra 通过 facade/RPC。
4. 只在声明单元内编辑，禁止迁移包路径、复制通用基座、跨域直连内部类。
5. 执行相关测试、Maven 编译和静态检查；记录命令与结果。

规则冲突、业务链路证据不足或需求不明时标记 `NEEDS-HUMAN-DECISION`，暂停相关变更。
