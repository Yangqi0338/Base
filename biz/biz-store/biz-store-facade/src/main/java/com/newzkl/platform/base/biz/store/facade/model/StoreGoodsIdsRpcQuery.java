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
     * 渠道商账号ID
     *
     * @ext 仅按渠道商解析商品SPU时使用, 明细查询忽略
     */
    private Long channelId;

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

    /**
     * 按渠道商与铺货记录ID列表构造
     *
     * @param channelId 渠道商账号ID
     * @param idList    铺货记录ID列表
     * @return 查询入参
     */
    public static StoreGoodsIdsRpcQuery of(Long channelId, List<Long> idList) {
        StoreGoodsIdsRpcQuery query = of(idList);
        query.setChannelId(channelId);
        return query;
    }
}
