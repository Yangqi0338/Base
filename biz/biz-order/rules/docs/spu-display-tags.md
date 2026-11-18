# 订单标签事实与响应投影

所有正式创建复用 OrderDomainImpl.orderAggCreate，在订单和 SKU 写入前由 OrderTagDomain 经本域 GoodsTagApi.capture 按原始 SPU 去重采集全部有效标签（含 `DELIVERY_TIME`/`SHORT_VIDEO`/`FREE_SHIPPING`/`HIGH_MARGIN`/`NEW_PRODUCT` 读时派生标签），保存在 OrderSpuInfo JSON。`FREE_SHIPPING` 在采集时按 SPU 的 `freightTemplateId` 批量查询运费模板、`freePost=YES` 命中，模板查询失败只丢该编码；`HIGH_MARGIN` 在采集时按 SKU 建议零售价与采购价判定，毛利率 ≥ 30% 且毛利额 > 20 元、任一 SKU 达标即命中；`NEW_PRODUCT` 在采集时按 SPU 的 `state` 与 `first_list_time` 推算，仅在售且未超过平台配置的新品周期时命中。OrderDomainImpl.orderAggSave 是既有订单的更新保存入口，只落库、不重新采集，支付或改价路径不会覆盖历史快照。快照只保存 `code` 和发货标签的可选 `deliveryDays`，不再单独保存参数映射。会员预览缓存不作为正式成交事实。重复订单沿用原唯一键失败路径，不覆盖已保存快照。历史快照的 `OrderSpuInfo.id` 为空或非数字时跳过标签查询与投影，不中断订单交易和响应。

成功无命中保存空集合；标签采集异常记录日志并允许交易继续。订单/SKU 写入异常继续抛出并走本地事务。旧 JSON 缺字段兼容且不补当前标签。

售后单创建成功与状态迁移成功后由 `RefundDomainImpl` 通过 `LocalMessageApi#publishRefundState` 发布 `RefundStateEvent`（`refund:state`），事件携带售后单、订单、商品、状态与发生时间；创建时 `sourceState` 为空，关闭时 `newState=CLOSE`。订阅方按需过滤，该事件不影响售后主流程和订单标签快照。

OrderTagViewService 生成独立副本，经 GoodsTagApi.historical 使用当前身份过滤，保留历史编码和发货天数。不裁剪缓存或内部对象。

| 入口 | 输出标签路径 |
|---|---|
| POST /sale/order/orderPage、GET /sale/order/orderVO | spuInfoList[].tags、SKU spuInfo.tags 及派生节点 |
| POST /sale/order/memberCreateOrder、getOrderCreateRes、createOrderAgain | 创建响应内相同商品节点 |
| POST /sale/order/commitMemberPayment | OrderRes 商品节点 |
| OrderFacade.apiList | ApiOrderVO.spuTags |
| OrderFacade.apiDetail | order.spuTags、orderItem[].tags |

OpenAPI 查询的身份只从可信 RPC 字段解析；列表和详情按渠道账号限定范围。接口不增加可由 HTTP 回写的可信身份，金额、运费与交易准入不由标签决定。

2026-11-13 修订后 OrderTagSnapshotTest、OrderTagPersistenceTest、OrderTagExposureTest、OrderTagFacadeContractTest 验证采集、失败状态、副本、旧 JSON 和授权输出。Spring 代理测试证明 SKU 写入异常触发事务管理器 rollback，不能替代真实数据库回滚证据。用户要求本次不运行 Docker/AutoTable 建表验证；实际命令见聚合仓 openspec/changes/add-spu-display-tags/tasks.md。

```mermaid
flowchart LR
    A[orderAggCreate] --> B[OrderTagDomain]
    B --> C[GoodsTagApi.capture]
    D[订单外部入口] --> E[OrderTagViewService]
    E --> F[GoodsTagApi.historical]
```
