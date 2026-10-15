package com.newzkl.platform.base.biz.market.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 按商品反查归属市场入参
 *
 * @author KC
 */
@Data
public class SpuMarketRpcQuery implements Serializable {

    /**
     * 商品ID列表
     *
     * @ext 为空直接返回空 Map, 不查全表
     */
    private List<Long> spuIds;

    /**
     * 按商品ID集合构造
     *
     * @param spuIds 商品ID集合
     * @return 查询入参
     */
    public static SpuMarketRpcQuery of(Collection<Long> spuIds) {
        SpuMarketRpcQuery query = new SpuMarketRpcQuery();
        query.setSpuIds(spuIds == null ? null : new ArrayList<>(spuIds));
        return query;
    }
}
