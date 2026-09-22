package com.newzkl.platform.base.biz.market.domain.adapt.api;

import java.util.List;

/**
 * 铺货可见性变更事件端口
 *
 * <p>向本域外广播商品上架可见性的变化, 具体投递方式由基础设施实现, 本域只声明意图</p>
 *
 * @author KC
 */
public interface StoreGoodsEventApi {

    /**
     * 投递铺货可见性变更（上架、下架、取消选品、删除、恢复后调用）
     *
     * @param spuIds 商品 ID 列表，空列表不投递
     */
    void publishListedChange(List<Long> spuIds);
}