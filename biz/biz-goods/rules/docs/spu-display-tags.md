# SPU 标签底座与展示

后端只负责两件事：当前 SPU 命中哪些标签，以及当前身份能否看到这些标签。展示区、排序、文案、折叠由前端按 `code` 决定，后端不维护展示目录，也不返回名称、分类、展示区、排序或描述。

`DisplayTagVO` 只包含 `code` 和可选的 `deliveryDays`。`code` 为稳定编码；`deliveryDays` 只出现在 `DELIVERY_TIME`，其余标签为空。发货天数映射：`DAY_LESS_1`→1、`DAY_LESS_2`→2、`DAY_LESS_3`→3、`DAY_LESS_7`→7、`DAY_MORE_7` 且 `maxDeliverDay > 7`→该天数，否则为空（表示大于七天但未配置具体上限）。

`DELIVERY_TIME` 由 `DeliveryTimeTagDomain` 按 SPU 发货配置在读取时派生；`SHORT_VIDEO` 由 `ShortVideoTagDomain` 经 `MaterialVideoApi.spuIdsWithVideos` 判断内容域 `SPU_VIDEO` 关联派生；`FREE_SHIPPING` 由 `FreeShippingTagDomain` 按 SPU 的 `freightTemplateId` 去重批量调用 `FreightTemplateApi`（`@RpcReference` → `FreightTemplateFacade.listByIds`）派生，模板 `freePost=YES` 命中，未配置模板、模板不存在或非包邮不命中；`HIGH_MARGIN` 由 `HighMarginTagDomain` 按 spuIds 一次批量读取 SKU，用建议零售价 `unitPrice` 与采购价 `supplyPrice` 配对计算：预计毛利额 = 建议零售价 − 采购价，预计毛利率 = 毛利额 ÷ 建议零售价；任一 SKU 同时满足毛利率 ≥ 30% 且毛利额 > 20 元即命中，价格缺失、为零或为负的 SKU 不参与判定；`NEW_PRODUCT` 由 `NewProductTagDomain` 按 spuIds 批量读取 SPU 的 `state` 与 `first_list_time` 派生，仅在 `state=SALE`、首次上架时间非空且距首次上架日期未超过 `platform.goods.tag.new-product-days`（默认 30 个自然日）时命中，第 31 个自然日自动取消。五者不写 `spu_tag`，`spu_tag` 只保存需要外部计算或人工维护的持久化标签；`GoodsTagProvider` 合并持久化标签与派生标签，派生结果覆盖同编码持久化行。商品列表/详情已有 `uploadVideoFlag` 时复用该标记，不重复查询内容域；其他入口单次批量查询。短视频或运费模板查询失败只丢对应编码并记录日志，其他标签正常返回。

`first_list_time` 只在 SPU 首次进入 `SALE` 时条件写入一次（`WHERE first_list_time IS NULL`），显式上架 `spuUp` 与审核通过直接置 `SALE` 两个入口都覆盖；下架重上、修改标题/价格/图片、重新审核都不重置。存量商品没有首次上架时间时不输出新品，不用创建时间或审核时间伪造。新品周期由 `GoodsTagProperties` 统一配置，改配置后下次查询即时生效，不需要重刷标签数据。

`SpuTagDefinition` 统一定义启停、身份名单和派生标记，不新增字典表或权限表。身份过滤不区分选品/铺货/订单场景：高毛利仅 CHANNEL(1002)/MMT_CHANNEL(1004) 可见，平台管理员、平台员工、会员、供应商、服务商和游客均不可见；其余启用标签对全部已识别身份可见；游客/未知身份为空。USER 客户端仍收敛为 MEMBER。

`SpuTagPolicy` 按开始包含、结束不包含过滤持久化标签有效期，按 `code` 稳定输出（仅确定性，不代表展示优先级），身份过滤后不截断。`spu_tag` 以 `(spu_id, tag_code)` 唯一，命中幂等写入，不命中物理移除；派生标签不可持久化。

`HOT_SALE` 和 `LOW_AFTER_SALES` 由 `plugin-bi` 的每日任务生产：先按 `(orderId, spuId)` 采集支付、退款与售后事实，再按近 30 天有效支付订单数、同三级类目排名/均值判定，最后经 `GoodsTagFacade.persisted` 读取现有结果、`GoodsTagFacade.maintain` 批量写入或移除，并带失效时间。读取路径与订单快照不变，详见 `Plugin/plugin-bi/rules/docs/spu-stat-tags.md`。

| 入口 | 请求 → 返回 | 链路 |
|---|---|---|
| POST /goods/spu/spuPage | SpuQuery → Page<SpuVO> | SpuController → SpuTagQueryService |
| POST /goods/spu/marketQueryAllSpu | SpuQuery → 商品分页 | 同上 |
| POST /goods/spu/marketSearchAllSpu | SpuQuery → 简化商品分页 | 同上，转换前补充 |
| GET /goods/spu/spu | id/needExtraInfo → SpuVO | GoodsQueryServiceImpl → SpuTagQueryService |
| GoodsTagFacade.current | GoodsTagsRpcQuery → List<SpuTagsVO> | GoodsTagProvider → SpuTagDomain/SpuTagPolicy |
| GoodsTagFacade.capture | GoodsTagCaptureRpcQuery → List<SpuTagsVO> | 可信内部完整采集，无 HTTP 路由 |
| GoodsTagFacade.historical | GoodsTagHistoryRpcQuery → List<SpuTagsVO> | 只过滤历史事实，不读当前关系 |

所有 RPC 入参为独立 Serializable 包装，不携带场景码。外部 tags 是只读授权视图；空页不查询，重复 SPU 去重批量读取。标签读取失败记录日志并返回空数组，原商品异常继续抛出。标签不改变商品可售、价格、运费或履约规则，不替代 market label。

用户要求本次不启动 Docker、不执行 AutoTable 建表验证，仅保留 SpuTagDO 声明。真实唯一约束、并发幂等写入、`delivery_days` 持久化和删除重建未验证。空表展示空数组，不自动生成命中。

2026-11-13 修订后定向测试覆盖身份矩阵、时间边界、发货天数派生、短视频派生、批量去重、空页、只读 JSON、浏览失败降级和短视频查询失败降级。实际命令和状态见聚合仓 openspec/changes/add-spu-display-tags/tasks.md。

```mermaid
flowchart LR
    A[原商品查询] --> B[SpuTagQueryService]
    B --> C[GoodsTagProvider]
    C --> D[SpuTagDomain]
    C --> E[SpuTagPolicy]
    D --> F[SpuTagRepository]
```
