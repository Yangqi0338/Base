# biz-finance 问题清单

已解决或正在解决的问题登记于此。每项须包含状态、证据、影响范围、负责人和验证命令；关闭问题须保留结论。

## 2026-12-15 渠道选品范围的租户判断进入财务域

- 状态为暂时保留，负责人待定。本次不改现有实现。
- `AccountPurseConfigDomainImpl` 通过 `TenantChannelPolicy` 决定缺省回显，`ConfigChannelRepositoryImpl` 用它校验写入范围并补齐新增配置的缺省值。财务域因此需要理解租户渠道和内部渠道的区别。
- 后续评估由 `plugin-platform` 通过 AOP 统一处理渠道身份、范围校验和默认值，让 `biz-finance` 只读写渠道配置。覆盖租户注册、服务费配置和 RPC 单独更新范围等入口，保留只改范围时不覆盖费率、只改费率时不覆盖范围的行为。A 侧未装配插件时仍按内部渠道运行。
- 在 Base 仓验证 `mvn -pl :biz-finance-application,:biz-finance-infrastructure -am test -Dmaven.test.skip=false -Dsurefire.failIfNoSpecifiedTests=false -Dtest=ChannelScopeWriteTest,AccountPurseConfigDomainImplPalletScopeTest,AccountConfigProviderPalletScopeTest`。迁移后需在插件侧补充同等校验。
