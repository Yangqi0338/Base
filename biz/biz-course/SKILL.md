---
name: biz-course
description: biz-course 业务域 施工手册。涉及该 Maven 单元的需求分析、代码修改、评审、排障或跨单元协作时必须使用；按能力加载 rules/docs，并用 CodeGraph 取得真实代码关系。
compatibility: Java 21, Maven, CodeGraph
author: project-platform
version: "1.1"
---

# biz-course 施工手册

## 全局施工协议

本技能是 biz-course 单元的施工入口。它只描述本单元的职责、行为和约束；项目归属、单元关系、跨单元路由由主管层提供。详细知识放在 rules/docs/，按任务加载，不要一次性读取全部文档。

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

### 能力1：需求拆解与课程能力查找

新增课程、分类、拥有关系、章节观看、收藏或最近学习需求时，先读取 `rules/docs/capability-template.md`，再按关键词加载 `course-catalog.md`、`course-ownership.md`、`watch-record.md` 或 `learning-collect-recent.md`。涉及购买、礼包、账户、订单、支付或财务时，同时读取对应单元技能，明确跨域契约后再拆解。

### 能力2：代码关系与影响评估

定位课程入口、支付回调、拥有关系或观看记录实现时，读取 `rules/docs/codegraph-query-guide.md`。必须查询 Controller/Consumer/Application/Domain、关系 Repository、Redis/消息和跨单元 port 的 callers、callees 与 impact；配置、SQL、事件字段无法由 CodeGraph 表达时才回退源码搜索。

### 能力3：施工与变更落地

修改前明确课程状态、身份维度、支付成功条件、观看事件字段、重复观看累加语义、Redis 批处理和落库补偿；修改后复查事务、幂等、身份隔离、缓存一致性、跨单元 port/facade 和兼容性。

### 能力4：pre Code Review 规范评估

提交真实 CR 前读取 `rules/docs/review-checklist.md`，重点检查课程编码和分类删除约束、`courseId + accountId + identity` 授权维度、支付回调幂等、事件携带的 `userId`、Redis 失败处理，以及 Mermaid 是否与 CodeGraph 关系一致。

### 能力5：问题排查与回归

出现课程购买、权限、观看次数或异步同步异常时，先读取 `rules/FindBugs.md` 与 `rules/docs/troubleshooting.md`，保存请求/回调、事件、Redis、数据库和身份证据。修复后验证未支付不可拥有、重复回调、重复观看累加、事件身份隔离和 Redis 失败回归。

### 能力6：入口与知识维护

新增或修改 Controller、消息消费者、定时任务或 RPC/Facade 时，读取 `rules/docs/endpoint-catalog.md`，只登记已由 CodeGraph 或源码确认的事实；课程状态、观看链路或跨域契约变化同步对应 docs 与本技能能力表。

## 已确认业务能力

| 能力 | 前置条件 | 当前链路 | 业务红线 | 详细资料 |
|---|---|---|---|---|
| 课程与分类 | 课程状态、编码、分类关系已确认 | CourseDomain -> repository/DAO | 课程编码不可随意修改；有课程的分类不可直接删 | rules/docs/course-catalog.md |
| 收藏与最近学习 | 登录态 userId、内容 identity=PLATFORM | LearningContentDomain -> CourseCollectRepository / watch_record 聚合查询 | userId 不信任入参；渠道商课程不进；删除内容不回显 | rules/docs/learning-collect-recent.md |
| 课程拥有关系 | `courseId`、`accountId`、当前 `identity` | purchase/payment port -> relation repository | 不能只按 accountId 授权；支付未成功不得写拥有关系 | rules/docs/course-ownership.md |
| 章节观看 | 章节存在、事件携带 userId | bufferWatch -> Redis -> syncBucketToDb -> DB | 重复观看累加；消费端不能重新读当前登录态 | rules/docs/watch-record.md |

### 课程拥有关系

- 唯一业务维度为 `courseId + accountId + identity`。
- 支付成功回调才允许写入 `CourseAccountRelation`，回调必须验证幂等语义。
- 课程购买、账户礼包、订单和财务信息分别读取对应单元技能，不得直接访问对方 infrastructure。

```mermaid
flowchart LR
    A[Purchase Controller] --> B[Course Application/Domain]
    B --> C[Order and Payment Port]
    C --> D[CourseAccountRelationRepository]
    D --> E[(Ownership Storage)]
```

### 章节观看

- 同步入口先确认章节存在，再补齐 `courseId/chapterNum`。
- 已有 `userId + courseChapterId` 记录时累计观看次数，否则新增。
- 异步入口写 Redis list，批量消费后调用 `saveOrUpdateByEvent` 落库；事件必须携带并校验 `userId`。

```mermaid
flowchart LR
    A[Watch Controller] --> B[bufferWatch]
    B --> C[(Redis List)]
    C --> D[syncBucketToDb]
    D --> E[saveOrUpdateByEvent]
    E --> F[(Watch Record DB)]
```

## 业务施工顺序

1. 先读课程目录、拥有关系或观看记录对应 docs。
2. 用 CodeGraph 查询入口、domain/application、repository、Redis/消息和跨域 port。
3. 明确身份、状态、幂等键和失败处理，再修改代码。
4. 修改后复查关系并补支付回调、身份隔离、重复观看和 Redis 失败测试。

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
