package com.newzkl.platform.base.biz.order.domain.adapt.api;

import com.newzkl.platform.base.biz.order.model.support.api.StoreRPCVO;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.facade.*;

import java.util.List;
import java.util.Map;

/**
 * 商品 SPU 出站端口
 *
 * @author KC
 */
public interface GoodsApi {

    List<ApiSkuVO> querySkuIdListByOutId(List<String> skuIdList);

    /**
     * 按 SPU_ID 批量查询商品信息(含渠道类型)
     *
     * @param spuIdList SPU_ID 列表
     * @return 商品信息列表
     */
    List<ApiSpuVO> apiSpuVOList(List<Long> spuIdList);

    Long selectBySkuId(Long channelId, Long storeId, Long skuId);

    /**
     * 按铺货行主键批量查询铺货明细
     *
     * @param storeGoodsIdList 铺货行 ID (store_goods 主键) 集
     * @return 铺货明细列表, 恒非 null; 不存在的主键不回行
     */
    List<StoreGoodsDetailRpcVO> storeGoodsByIds(List<Long> storeGoodsIdList);

    /**
     * 校验下单商品(V2)
     *
     * @param checkReq  校验请求(渠道/门店/收货地址)
     * @param goodsList 下单商品列表
     * @return 校验结果, 含拆单后的商品分布信息
     */
    PlatformResult<OrderGoodsCheckV2Res> orderCheck(OrderGoodsCheckReq checkReq, List<GoodsVO> goodsList);

    /**
     * 按门店ID批量查询门店信息
     *
     * @param storeIdList 门店ID列表
     * @return 门店信息列表, 恒非 null
     */
    List<StoreRPCVO> batchQueryStoreInfo(List<Long> storeIdList);

    /**
     * 批量扣减 SKU 库存
     *
     * <p>支付成功后调用，不做超卖校验，直接扣减并发布库存变更事件。</p>
     *
     * @param skuQuantityMap skuId → 购买数量
     * @param spuIdMap       skuId → spuId（冗余，供事件携带）
     * @param orderNo        订单号（用于事件溯源）
     */
    void deductStock(Map<Long, Integer> skuQuantityMap,
                     Map<Long, Long> spuIdMap,
                     String orderNo);
}
