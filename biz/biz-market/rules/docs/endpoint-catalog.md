# 入口目录

维护本单元已经 CodeGraph 确认的 HTTP Controller、消息消费者、定时任务和 RPC/Facade 入口。

| 类型 | 类/处理器 | Endpoint/Topic/Job | 输入 | 身份/权限 | 下游 | CodeGraph 查询日期 |
|---|---|---|---|---|---|---|
| HTTP POST | MarketController.platformSupplierBindMarket | /market/platformSupplierBindMarket | marketId/supplierId/supplierName | ADMIN + 市场绑定供应商 | MarketSupplierRelationService → MarketDomain/GoodsRelationDomain/SupplierApi/GoodsApi | 2026-11-21 codegraph explore platformSupplierBindMarket |
| RPC | MarketRelationProvider.bindSupplierMarkets | bindSupplierMarkets | channelId/supplierId | 渠道商注册初始化 | MarketChannelRelationService → MarketDomain/FinanceApi | 2026-11-21 codegraph explore MarketRelationFacade |

禁止使用猜测路径；新增入口后同步 SKILL.md 的端点表。

## SPU 标签展示

已实现能力、已核实入口和验证边界见 [SPU 标签能力卡片](spu-display-tags.md)
