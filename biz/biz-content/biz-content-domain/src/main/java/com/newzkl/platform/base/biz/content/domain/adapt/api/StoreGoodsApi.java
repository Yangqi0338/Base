package com.newzkl.platform.base.biz.content.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;

import java.util.List;

/**
 * 门店商品出站端口
 *
 * @author KC
 */
public interface StoreGoodsApi {

    /**
     * 按门店商品记录ID列表批量查询铺货详情
     *
     * @param storeGoodsIdList 门店商品记录ID列表
     * @return 铺货详情列表
     */
    List<StoreGoodsDetailRpcVO> listByIds(List<Long> storeGoodsIdList);
}
