# 铺货商品标签展示

前置条件是原认证和铺货范围校验通过。POST /distribution/queryDistributions（StoreGoodsQuery → Page<StoreGoodsRes>）和 GET /distribution/getDistributionGoodsDetail（goodsId/storeId → DistributionGoodsDetailRes）新增只读 tags。标签元素只含 `code` 和发货标签的可选 `deliveryDays`。

StoreGoodsController/StoreGoodsServiceImpl → StoreGoodsTagService → 本域 GoodsTagApi → infrastructure @RpcReference GoodsTagFacade.current。按原始 spuId 查询；兼容列表遗留记录缺 spuId 时回落 goodsId。身份从认证上下文取得，USER 收敛 MEMBER；不再区分铺货场景。重复原始 SPU 只批量读一次，不向 StoreGoodsInfo 复制标签。

重新查询反映当前关系；标签异常记录日志并返回空数组。原范围、上下架、价格、销量等业务保持原语义；推荐和随机响应未补标签，默认空数组。高毛利权限由统一商品策略控制，不读客户端身份。

2026-11-13 修订后 StoreGoodsTagQueryTest 验证同源批量和故障兼容；两份既有门店测试移除了生产代码已不存在的 DistributionApi mock 及构造参数，保留原断言。命令见聚合仓 openspec/changes/add-spu-display-tags/tasks.md。未启动应用或数据库联调。

```mermaid
flowchart LR
    A[铺货列表或详情] --> B[StoreGoodsTagService]
    B --> C[GoodsTagApi]
    C --> D[GoodsTagFacade]
```
