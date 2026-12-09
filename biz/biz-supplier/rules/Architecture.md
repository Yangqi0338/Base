# biz-supplier 模块架构规则

## 唯一入口

`biz-supplier` 只能通过 `biz-account` 的 `IdentityService` SPI 访问：

- 调用方：其他 `biz-*` / `plugin-*`；
- SPI 定义在 `biz-account-domain` 的 `domain.policy.IdentityService`
- `biz-supplier-application` 的 `SupplierIdentityPolicy` 继承 `AbsIdentityPolicy`，由 Platform 和 SCM 共用
- 终点：`biz-supplier.domain`。

## 禁止

- 其他 `biz-*` / `plugin-*` 直接 import `com.newzkl.platform.base.biz.supplier.**`；
- `domain` 依赖 `infrastructure`；
- `SupplierRepository` / `SupplierDomain` 收发 `SupplierDO`；
- `plugin-scm` 直接依赖 `biz-supplier-infrastructure`；
- 在 `biz-supplier` 之外复制供应商状态流转逻辑。

## 契约归属

- `SupplierVO`、`SupplierQuery`、`SupplierAuditRes` 等 SPI 契约放在 `biz-account`；
- `SupplierDTO`、`SupplierDO`、`SupplierRepository` 留在 `biz-supplier`；
- 其他域需要新能力时，先扩展 `IdentityService`，不要引用 `biz-supplier`。
