---
name: biz-supplier
description: biz-supplier 供应商域施工手册。涉及供应商主数据、入驻审核、保证金、账期、行业或供应商查询时必须使用；本域唯一入口是 biz-account 的 IdentityService SPI。
compatibility: Java 21, Maven, MyBatis-Plus
author: project-platform
version: "1.1"
---

# biz-supplier 施工手册

## 1. 单元定位

`biz-supplier` 是供应商业务域，负责：

- 供应商主数据（`supplier` 表）；
- 入驻资质审核状态；
- 保证金状态与回写；
- 账期状态与配置；
- 行业与供应商分页/详情。

不负责：

- 账号、角色、权限、登录态；
- 审核台编排、保证金流水；
- 租户解析、请求路由；
- 订单/结算/市场关系。

## 2. 唯一访问路径（强制）

`biz-supplier` **只允许**通过 `biz-account` 的 `IdentityService` SPI 访问：

```text
调用方（biz-* / plugin-*）
    → biz-account.domain.policy.IdentityService
    → biz-supplier.application.policy.SupplierIdentityPolicy
    → biz-supplier.domain
```

硬性规则：

1. 其他 `biz-*`、`plugin-*` **不得直接 import** `com.newzkl.platform.base.biz.supplier.**` 下的任何类。
2. 需要供应商能力时，在 `biz-account` 的 `IdentityService` 增加方法，并使用 `biz-account` 自己的
   `SupplierVO`、`SupplierQuery`、`SupplierAuditRes` 等契约类型。
3. `biz-supplier` 的 `SupplierDTO`、`SupplierDO`、`SupplierRepository` 不对外暴露。
4. Platform 和 SCM 装配同一个 `SupplierIdentityPolicy`，由 `AbsIdentityPolicy` 拒绝身份策略未支持的操作。
5. 以“只读”“复用查询”“少写一个接口”为由直接引用 `biz-supplier`，均视为架构违规。

## 3. 分层结构

```text
biz-supplier-model           SupplierDTO、SupplierQuery、SupplierExt
biz-supplier-domain          SupplierDomain、SupplierRepository（DTO 出入）
biz-supplier-infrastructure  SupplierDAO(getLw)、SupplierDO、SupplierRepositoryImpl
biz-supplier-application     SupplierIdentityPolicy
biz-supplier-action          /api/suppliers 入口
```

依赖方向：

```text
action → domain
application → domain
infrastructure → domain
domain → model
```

禁止：

- `domain` import `SupplierDAO` / `SupplierDO`；
- `domain` 返回 DO；
- `application` 返回 DO；
- `facade` 暴露内部 model；
- 其他域直接依赖 `biz-supplier`。

## 4. 新增能力的标准动作

1. 先判断是否属于供应商域；属于则在本域加 `SupplierDomain` 方法。
2. 如果调用方是其他 biz/plugin，先在 `biz-account` 的 `IdentityService` 定义契约，再在 `SupplierIdentityPolicy` 实现。
3. `SupplierRepository` 只收/发 `SupplierDTO`；DAO 用 `getLw`，不写注解 SQL。
4. 状态流转使用 CAS（`editCas`），不要先查后改。
5. 改完在 `Base` 安装 `biz-supplier`、`biz-account`，再编译对应入口插件。

## 5. 反例

- ❌ `plugin-audit` 直接 import `SupplierClientDomain` / `biz-supplier.model.*`。
- ❌ `biz-order` 直接查 `supplier` 表。
- ❌ `SupplierDomain` 注入 `SupplierDAO`。
- ❌ `SupplierRepository` 返回 `SupplierDO`。
- ❌ 在 `SupplierController` 里直接做审核状态流转。

## 6. 当前入口

| 入口 | 归属 | 说明 |
|---|---|---|
| `/api/suppliers/**` | `biz-supplier-action` | 供应商基础查询/分页 |
| `IdentityService` | `biz-account-domain` | 身份生命周期与身份专属业务 SPI |
| `SupplierIdentityPolicy` | `biz-supplier-application` | 供应商注册、审核、保证金、账期 |
| `plugin-kxwl` | `Plugin/plugin-kxwl` | SCM 具体供应商处理器 |
