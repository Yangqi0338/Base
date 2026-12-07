---
name: biz-content
description: biz-content 业务域 施工手册。涉及该 Maven 单元的需求分析、代码修改、评审、排障或跨单元协作时必须使用；按能力加载 rules/docs，并用 CodeGraph 取得真实代码关系。
compatibility: Java 21, Maven, CodeGraph
author: project-platform
version: "1.2"
---

# biz-content 施工手册

## 全局施工协议

本技能是 biz-content 单元的施工入口。它只描述本单元的职责、行为和约束；项目归属、单元关系、跨单元路由由主管层提供。详细知识放在 rules/docs/，按任务加载，不要一次性读取全部文档。

### 开始前必须完成

1. 读取本单元 rules/Architecture.md、rules/Constitution.md、rules/FindBugs.md。
2. 判断任务模式：新增能力、修改能力、问题修复、代码评审、链路排障；再按 rules/docs/README.md 选择文档。
3. 运行 codegraph status <仓库根>。有待同步改动时先运行 codegraph sync <仓库根>。
4. 必须用 codegraph explore、codegraph callers、codegraph callees、codegraph impact 查询入口、调用链、跨单元边界和影响范围。CodeGraph 不足时才回退 rg，并在结果中标明缺口。
5. 修改前写清楚目标能力、前置条件、状态变化、红线、验收；修改后重新查询关系，再测试和编译。

### 不可自行假设

- 不得把 Mermaid、旧文档或类名猜测当作代码事实；事实须有 CodeGraph 或源码证据。
- 未确认的幂等、事务、权限、状态转换、重试和数据归属，标记 NEEDS-HUMAN-DECISION。
- 跨单元调用不得直接进入对方 infrastructure；先读取对方 SKILL.md，再确认公开 port/facade 契约。

## 能力总览

| 能力 | 触发语句/对象 | 首读文档 | 主要入口 | 验收重点 |
|---|---|---|---|---|
| 能力 A | 需求涉及本单元新增功能 | rules/docs/capability-template.md | CodeGraph route/class | 行为契约、状态和红线 |
| 能力 B | 修改已有链路或接口 | rules/docs/codegraph-query-guide.md | callers/callees/impact | 关系未破坏、兼容性 |
| 能力 C | 报错、数据异常、链路中断 | rules/docs/troubleshooting.md | route -> service -> repository | 复现证据、根因、回归 |
| 能力 D | 提交前规范检查 | rules/docs/review-checklist.md | 变更文件与影响图 | 分层、依赖、测试、文档 |
| 能力 E | 新增或修改 Controller、消息、任务、RPC/Facade | rules/docs/endpoint-catalog.md | CodeGraph route/handler | 入口契约、权限和下游关系 |
| 能力 F | 维护本单元知识与问题台账 | rules/docs/README.md | SKILL.md、rules、docs | 事实来源、状态和证据可追溯 |

能力名称、端点和链路只可在取得证据后补充；本表是路由，不替代能力事实。

## 按能力加载资料

### 能力1：需求拆解与能力卡片

用户提出新增业务、修改业务行为或补充需求规范时，先加载 rules/docs/capability-template.md，再按关键词加载本单元的业务资料。能力卡片必须先写清触发、前置条件、输入、状态、结果、副作用、红线和验收；缺失事实标记 NEEDS-HUMAN-DECISION，不得用默认值补齐。

### 能力2：代码关系与影响评估

用户要求定位实现、追踪链路、判断影响范围或准备改动时，加载 rules/docs/codegraph-query-guide.md。先查入口，再查 callers、callees、impact，把结果登记到任务记录；只有 CodeGraph 无索引或无法表达配置/SQL 时，才用 rg 或源码阅读补充。

### 能力3：施工与变更落地

需求已明确且影响范围已确认时，按本单元三份 rules 和对应业务资料施工。修改前登记端点、跨单元契约和验收命令；修改后复查调用关系、依赖方向、状态/幂等和兼容性。任何跨单元需求，先读对方 SKILL.md 与 rules/docs/README.md，再通过公开 port/facade 交接。

### 能力4：pre Code Review 规范评估

代码准备提交真实 CR 前，加载 rules/docs/review-checklist.md，只检查本次变更实际涉及的能力和模块。检查规则读取证据、分层、依赖方向、身份权限、状态转换、事务、缓存、事件、异常、测试、端点目录和 Mermaid；证据不完整时输出 NEEDS-HUMAN-DECISION，不得用“看起来正确”替代验证。

### 能力5：问题排查与回归

出现错误、数据异常、链路中断或回归失败时，先加载 rules/FindBugs.md 与 rules/docs/troubleshooting.md，记录症状、入口、时间、CodeGraph 关系、日志/请求/数据证据和根因假设。修复后必须执行复现用例、回归测试、编译或静态检查，并更新问题清单状态。

### 能力6：入口目录与知识维护

新增或修改 Controller、消息消费者、定时任务、RPC/Facade 时，加载 rules/docs/endpoint-catalog.md，只登记已经由 CodeGraph 或源码确认的事实。业务链路变化同步能力卡片和 Mermaid；规则变化同步本单元 rules/，不得把主管层 Project.md、skills.md 复制到本单元。

## 任务分流

```text
需求/问题 -> 判断是否跨单元 -> 读取规则与 docs -> CodeGraph status/sync
-> 定位入口和影响范围 -> 形成能力卡片或排障记录 -> 修改/修复
-> CodeGraph 复核 -> 测试、编译、规范检查
```

## 单元边界

| 层/目录 | 可以做什么 | 禁止什么 |
|---|---|---|
| action | HTTP、消息、任务入口与参数适配 | 复杂业务决策、直接访问 DAO |
| application | 用例编排、事务边界、跨域协调 | 绕过 domain port 访问外部实现 |
| domain | 业务规则、聚合、领域服务、出站 port | 依赖 infrastructure 具体实现 |
| infrastructure | DAO、Repository、RPC/Facade 实现 | 反向修改领域语义、泄漏内部模型 |
| model | 请求、响应、DTO、事件、枚举 | 隐藏业务副作用、持有基础设施状态 |

## Controller/入口端点登记

| 类型 | 类/处理器 | Endpoint/Topic/Job | 触发条件 | 身份/权限 | 下游链路 | CodeGraph 证据 |
|---|---|---|---|---|---|---|
| 待补 | 先用 CodeGraph 查询 | 待补 | 待补 | 待补 | 待补 | 命令 + 日期 |
| HTTP POST | MaterialController.detail | /material/detail | 账号下素材业务号 | SUPPLIER，当前 accountId | MaterialServiceImpl → MaterialDomain.detail → MaterialRepository.findByNo | 2026-10-22 sync / callees MaterialController.detail |
| HTTP POST | MaterialController.edit | /material/edit | 素材内容与展示信息更新 | SUPPLIER，当前 accountId | MaterialDomain.edit → MaterialFileApi / MaterialRepository.updateContent / MaterialRelationRepository.update；SPU_VIDEO 展示字段变化经 MessageApi 发布 material:edit | 2026-11-19 sync / explore MaterialDomainImpl.edit |
| RPC | MaterialRelationFacade.prepareSpuVideo | prepareSpuVideo | 商品创建准备素材 | 当前 accountId，源素材账号归属校验 | MaterialRelationFacadeImpl → MaterialDomain.prepareSpuVideo → MaterialRepository / MaterialFileApi | 2026-11-12 源码核对；CodeGraph 未初始化 |
| RPC | MaterialFacade.spuVideoCounts | spuVideoCounts | 当前页 SPU 主键列表 | 无账号上下文，按 SPU 主键统计 | MaterialFacadeImpl → MaterialDomain.spuVideoCounts → MaterialRelationRepository；按 bizId 分组、materialId 去重 | 2026-12-07 MaterialSpuVideoCountTest |
| RPC | MaterialRelationFacade.appendSpuVideoRelations | appendSpuVideoRelations | 商品保存后追加关系 | 素材与 SPU 均属当前 accountId | MaterialRelationFacadeImpl → MaterialDomain.appendSpuVideoRelations → MaterialRelationDomain → MaterialRelationRepository | 2026-11-12 源码核对；CodeGraph 未初始化 |
| HTTP POST | MaterialController.unbindSpuVideo | /material/spuVideo/unbind | 供应商解除素材与 SPU 关系 | SUPPLIER，当前 accountId | MaterialDomain.unbindSpuVideos → MaterialRelationRepository / VideoRepository / StoreGoodsApi | 2026-11-16 MaterialDomainUnbindTest |
| RPC | MaterialFacade.submitAudit/passAudit/refuseAudit/passSpuVideos | 素材审核与商品审核联动 | 独立提交/审核或 SPU 审核通过 | 供应商归属、CAS 前置状态 | MaterialFacadeImpl → MaterialDomain → MaterialRepository.updateAuditState | 2026-11-16 MaterialAuditStateTest、SpuDomainImplTest |
| MQ | MaterialEditConsumer | material:edit / material-edit-video-message | SPU_VIDEO 的 name/description/videoShowSpuName 实际变化 | 内部消息，负载仅 materialId | VideoDomain.syncMaterialDisplay → MaterialRepository / MaterialRelationRepository / VideoRepository，仅更新 NORMAL video | 2026-11-19 源码与生产编译核对 |
| MQ 生产 | MessageApiImpl | material:create | bizType 非空素材真实新增 | 无 | MaterialDomainImpl → MaterialCreatedEvent(materialId/supplierId/occurredAt) | 2026-11-23 sync / impact MaterialDomainImpl |
| HTTP POST | MaterialController.delete | /material/delete | 批量删除素材 | 当前 accountId | MaterialDomain.delete：业务素材保留绑定守卫；普通素材连带删 SPU_MATERIAL 关系、商品 video 不动，按文件夹发 -N 计数 | 2026-12-02 MaterialDomainImplFolderTest |
| HTTP POST | MaterialController.move | /material/move | 批量移动普通素材到文件夹 | 当前 accountId，目标文件夹经 FolderFacade 校验归属 | MaterialDomain.move → FolderApi.resolve → MaterialRepository.moveFolder(按原文件夹条件更新) → 按影响行数发计数 | 2026-12-02 MaterialDomainImplFolderTest |
| HTTP POST | MaterialController.capacity | /material/capacity | 素材库容量 | 当前 accountId | used=普通素材条数，max=MaterialProperties.maxCount | 2026-12-02 MaterialDomainImplFolderTest |
| HTTP POST | MaterialController.spuStat | /material/spuStat | 普通素材关联商品统计 | 当前 accountId | SPU_MATERIAL 关系按商品聚合：前 topN(默认 3) 商品+数量、全部 spuId；商品信息 SpuInfoApi 实时查 | 2026-12-02 MaterialDomainImplFolderTest |
| MQ 生产 | FolderApiImpl | folder:count | 普通素材上传/删除/移动 | 无 | MaterialFolderCountEvent(accountId, items[folderId, delta]) → biz-sys FolderCountConsumer 原子增减 folder.count | 2026-12-02 源码核对 |
| MQ 生产 | MessageApiImpl | material:relation:create | 上传、追加或项目关系真实写入 | 无 | MaterialDomainImpl → MaterialRelationCreatedEvent(materialId/bizId)，一次动作携带全部关系 | 2026-11-23 sync / impact MaterialDomainImpl |
| MQ 生产 | MessageApiImpl | video:reference:create | 渠道正常 video 保存成功 | 无 | VideoDomainImpl.createGoodsVideo → VideoReferenceCreatedEvent | 2026-11-23 sync / impact MaterialDomainImpl |
| HTTP 迁移 | VideoController.getRecommendList | 原 /admin/video/getRecommendList 已移除 | 原 member 视频推荐入口迁移 | plugin-wxapp 匿名路由 | /wxapi/admin/video/getRecommendList → VideoDomain | 2026-11-27 VideoControllerRouteTest |

端点表只登记已确认的 route、消息消费者或任务入口。路径、HTTP 方法、参数、权限和调用方不得凭空填写。

## 能力卡片规范

每新增一个业务能力，必须形成一张卡片，至少包含：触发、前置条件、输入、CodeGraph 链路、状态变化、结果、副作用、红线、异常、幂等键、验证命令。

```mermaid
flowchart LR
    A[入口] --> B[Application]
    B --> C[Domain]
    C --> D[Repository or API]
    D --> E[(Storage or Remote)]
```

该图是阅读导航；落地前必须用 CodeGraph 替换占位节点，并在卡片中记录查询证据。

## 四种施工模式

### 新增能力

先登记能力卡片、端点、状态机和跨单元契约，再写代码。缺少行为定义时不得先造表或先扩展 DTO。

### 修改已有能力

先查询 callers、callees、impact，列出现有调用方、数据写入点和兼容约束；保留外部契约，除非需求明确变更。

### 问题修复

先读取 rules/FindBugs.md 与 rules/docs/troubleshooting.md，建立复现证据和根因假设；修复后补回归验证，并更新问题状态。

### 代码评审

按 rules/docs/review-checklist.md 检查规则读取、CodeGraph 关系、分层、跨单元契约、状态/幂等、异常、测试和文档；发现证据不足则标记 NEEDS-HUMAN-DECISION。

## 交付报告格式

```text
能力/问题：
触发入口：
读取规则与文档：
CodeGraph 查询：
影响范围：
业务红线检查：
修改结果：
测试与编译：
未解决风险：
```

## 验收门禁

- [ ] 三份本单元 rules 已读取
- [ ] 对应 rules/docs 已按任务加载
- [ ] CodeGraph status/sync 已执行
- [ ] 入口、调用链、跨单元边界已有证据
- [ ] 端点表与 Mermaid 无未经验证事实
- [ ] 红线、问题清单和兼容性已检查
- [ ] 测试、Maven 编译或静态检查已执行
- [ ] 修改后 CodeGraph 关系已复核
- [ ] 交付报告已说明证据和未解决风险

## 相关单元

涉及 biz-*、plugin-* 或 core-* 时，读取对方对应 SKILL.md 与 rules/docs；涉及 common/ddd 下任一分层目录时，统一读取 common/ddd/SKILL.md 与 common/ddd/rules/docs。跨单元调用必须通过公开契约。Java 改动加载 ddd-architecture、java-architecture。
