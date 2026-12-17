---
name: biz-user
description: biz-user 业务域 施工手册。涉及该 Maven 单元的需求分析、代码修改、评审、排障或跨单元协作时必须使用；按能力加载 rules/docs，并用 CodeGraph 取得真实代码关系。
compatibility: Java 21, Maven, CodeGraph
author: project-platform
version: "1.1"
---

# biz-user 施工手册

## 全局施工协议

本技能是 biz-user 单元的施工入口。它只描述本单元的职责、行为和约束；项目归属、单元关系、跨单元路由由主管层提供。详细知识放在 rules/docs/，按任务加载，不要一次性读取全部文档。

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

### 能力1：需求拆解与业务能力查找

新增用户、收藏、关注、邀请或互动需求时，先读取 `rules/docs/capability-template.md`，再按关键词加载 `collection.md`、`follow.md`、`invite.md` 或 `interaction.md`。若需求涉及收藏礼包，必须同时读取 `biz-account/SKILL.md` 及其相关 `rules/docs`，拆开收藏关系和账户权益后再落方案。

### 能力2：代码关系与影响评估

定位用户入口、收藏链路、关注关系或互动实现时，读取 `rules/docs/codegraph-query-guide.md`。必须查询 Controller/Application/Domain/Repository、StoreGoodsApi 或跨单元 port 的 callers、callees 和 impact；CodeGraph 无法表达的 SQL、配置和字符串才用源码搜索补证。

### 能力3：施工与变更落地

修改前明确登录身份来源、目标对象、重复调用语义、逻辑删除和远程富化失败处理；修改后复查用户隔离、关系方向、跨域契约和快照兼容性。跨单元只依赖公开 port/facade，不得进入对方 infrastructure。

### 能力4：pre Code Review 规范评估

提交真实 CR 前读取 `rules/docs/review-checklist.md`，重点检查 userId 是否来自登录上下文、用户是否可操作他人数据、收藏对象是否为有效铺货、关注方向是否反转、重复收藏/关注是否符合已确认语义，以及 Mermaid 与 CodeGraph 是否一致。

### 能力5：问题排查与回归

出现收藏、关注或互动异常时，先读取 `rules/FindBugs.md` 与 `rules/docs/troubleshooting.md`，保存入口请求、身份、远程 API 返回、逻辑删除记录和数据快照证据。修复后验证无效铺货、重复操作、取消后再操作、富化失败和用户隔离。

### 能力6：入口与知识维护

新增或修改 Controller、RPC/Facade、消息或任务入口时，读取 `rules/docs/endpoint-catalog.md`，只登记已由 CodeGraph 或源码确认的路径、参数、权限和下游关系；业务变化同步对应 docs 与本技能能力表。

## 已确认业务能力

| 能力 | 前置条件 | 当前链路 | 业务红线 | 详细资料 |
|---|---|---|---|---|
| 收藏商品 | 当前用户、有效 `storeGoodsId`、铺货存在 | collection service -> StoreGoodsApi -> repository | 用户隔离、逻辑删除、实时富化失败保留快照 | rules/docs/collection.md |
| 用户关注 | 当前登录用户、目标用户不能是自己 | controller -> follow domain -> repository | 自关注拒绝、重复关注幂等、following/follower 方向不可反 | rules/docs/follow.md |
| 用户互动 | 互动类型和请求模型已确认 | controller -> interaction domain/provider -> repository | 未确认的重复、计数和幂等语义不得猜 | rules/docs/interaction.md |
| 邀请小程序码 | 当前登录用户、Nacos `wx.ma.*` 已配置 | controller -> invite domain -> WxacodeApi -> gateway/wechatma | scene 只放 `i=<账号ID>`、secret 不进日志、不落邀请记录(未签)、海报合成在前端 | rules/docs/invite.md |
| 我的团队查询 | 当前登录用户 | controller -> UserTeamDomain -> AccountTeamApi -> biz-account Facade | 直邀口径(inviteAccountId=当前账号)、不剔除已注销、手机号脱敏不出账户域、邀请树表未签不施工 | rules/docs/invite.md |
| 群分享小程序码 | Nacos `wx.ma.*` 已配置 | controller -> invite domain -> WxacodeApi -> gateway/wechatma | query 只放 `groupId=<群ID>`、群 ID 不校验(属 IM 域)、不循环调用(额度 10 万) | rules/docs/invite.md |

### 收藏商品

- 收藏对象是 `storeGoodsId`，收藏前经 `StoreGoodsApi.selectById` 校验铺货存在。
- 快照回填 `storeId`、`spuId`、`skuId`；价格缺失时取铺货销售价。
- 查询实时调用 `StoreGoodsApi.listByIds` 富化；铺货删除或富化失败不得清空历史收藏快照。
- 收藏礼包要拆分收藏关系与账户礼包权益，先读取 `biz-account/SKILL.md`，不得把礼包状态塞入收藏表。

```mermaid
flowchart LR
    A[Collection Controller/Application] --> B[UserCollectionServiceImpl]
    B --> C[StoreGoodsApi]
    C --> D[biz-store Facade]
    B --> E[UserCollectionRepository]
    E --> F[(Collection Storage)]
```

### 用户关注

- 关注者从 `SecurityUtils.getAccountId()` 获取，不能用请求字段替换登录身份。
- 不能关注自己；重复关注幂等成功；following 返回被关注者，follower 返回关注者。
- 当前域只管理关系，不直接富化其他域用户资料。

## 业务施工顺序

1. 先读对应 `rules/docs/*.md`。
2. 用 CodeGraph 查询 Controller、domain/application、repository 和跨域 API。
3. 将确认的前置条件、链路、状态、红线补入能力卡片。
4. 修改代码并复查 CodeGraph；补重复、边界、权限和跨域契约测试。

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
| HTTP | TenantController#qrcode | GET /user/invite/qrcode | 海报邀请 | `@ApiPending` + `@FuncPermission("生成邀请小程序码")` | TenantUserInviteDomain.inviteQrcode -> WxacodeApi -> WechatMaGateway | 直读源码 2026-11-06(codegraph CLI 本机不可用) |
| HTTP | TenantController#groupQrcode | GET tenant/group-qrcode | 群分享拉新 | `@ApiPending` + `@FuncPermission("群小程序码")` | TenantUserInviteDomain.groupQrcode -> WxacodeApi -> WechatMaGateway | 直读源码 2026-11-06(codegraph CLI 本机不可用) |
| HTTP | TenantController#userTenant | GET /tenant | 前端取当前租户 | 无 | TenantConfig 配置直读 | 直读源码 2026-11-06(codegraph CLI 本机不可用) |
| HTTP | UserTeamController#summary | GET /user/team/summary | 我的团队卡片汇总(直邀总人数+邀请人昵称) | `@ApiPending` + 类级 `@FuncPermission("我的团队")`,账号ID取登录态 | UserTeamDomain.teamSummary -> AccountTeamApi -> AccountFacade.inviteePage/accountInfo | 直读源码 2026-11-26(codegraph CLI 本机不可用) |
| HTTP | UserTeamController#invitees | GET /user/team/invitees | 我的团队明细分页(直邀,邀请时间倒序,手机号脱敏) | `@ApiPending` + 类级 `@FuncPermission("我的团队")`,账号ID取登录态 | UserTeamDomain.inviteePage -> AccountTeamApi -> AccountFacade.inviteePage | 直读源码 2026-11-26(codegraph CLI 本机不可用) |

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
