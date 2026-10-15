package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 铺货明细批量查询入参
 *
 * @author KC
 */
@Data
public class StoreGoodsIdsRpcQuery implements Serializable {

    /**
     * 铺货记录ID列表
     *
     * @ext 为空返回空列表
     */
    private List<Long> idList;

    /**
     * 按铺货记录ID列表构造
     *
     * @param idList 铺货记录ID列表
     * @return 查询入参
     */
    public static StoreGoodsIdsRpcQuery of(List<Long> idList) {
        StoreGoodsIdsRpcQuery query = new StoreGoodsIdsRpcQuery();
        query.setIdList(idList);
        return query;
    }
}
