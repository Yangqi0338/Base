# 市场选品标签展示

前置条件是原认证和选品范围校验已通过。POST /marketGoods/platformQueryMarketGoodsList（GoodsListQuery）及 POST /marketGoods/channelQuerySelectGoodsList（MarketGoodsQuery）保留原分页主体，在 GoodsRelationListVO.tags 补充当前可见结果。标签元素只含 `code` 和发货标签的可选 `deliveryDays`，展示区、排序和文案由前端决定。

链路为 MarketGoodsController → MarketGoodsTagService → 本域 GoodsTagApi → infrastructure @RpcReference GoodsTagFacade.current。以 goodsId 指向的平台 SPU 去重，从认证上下文取身份，USER 收敛 MEMBER。空页不查询；读取标签异常只清空 tags 并记录日志。身份过滤不区分选品/铺货场景。

不增加关系写入，不复制铺货快照，不修改原 market label；不得从请求体扩大身份，不按页面折叠数量裁剪后端结果。高毛利可见性统一归商品定义，接口无后台绕过。

2026-11-13 修订后 MarketGoodsTagQueryTest 验证批量、身份读取、空列表和读取失败兼容。命令和证据见聚合仓 openspec/changes/add-spu-display-tags/tasks.md；真实应用 HTTP/数据库联调未执行。

```mermaid
flowchart LR
    A[MarketGoodsController] --> B[MarketGoodsTagService]
    B --> C[GoodsTagApi]
    C --> D[GoodsTagFacade]
```
