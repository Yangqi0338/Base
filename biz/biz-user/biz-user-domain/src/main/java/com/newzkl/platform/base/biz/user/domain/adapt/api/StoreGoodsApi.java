package com.newzkl.platform.base.biz.user.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.StoreGoodsRandomRpcRes;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;

import java.util.List;
import java.util.Map;

/**
 * 铺货出站端口
 *
 * @author KC
 */
public interface StoreGoodsApi {

    /**
     * 按铺货ID查铺货详情
     *
     * @param storeGoodsId 铺货ID
     * @return 铺货详情, 不存在返回 null
     */
    StoreGoodsDetailRpcVO selectById(Long storeGoodsId);

    /**
     * 按铺货ID列表批量查铺货详情
     *
     * @param storeGoodsIdList 铺货ID列表
     * @return 铺货详情列表
     */
    List<StoreGoodsDetailRpcVO> listByIds(List<Long> storeGoodsIdList);
}
