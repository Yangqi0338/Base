package com.newzkl.platform.base.biz.market.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 渠道商选品范围回筛入参
 *
 * @author KC
 */
@Data
public class SelectionScopeRpcQuery implements Serializable {

    /**
     * 渠道商账号ID
     */
    private Long channelId;

    /**
     * 候选商品ID列表
     */
    private List<Long> spuIds;

    /**
     * 按渠道商与候选商品构造
     *
     * @param channelId 渠道商账号ID
     * @param spuIds 候选商品ID列表
     * @return 查询入参
     */
    public static SelectionScopeRpcQuery of(Long channelId, List<Long> spuIds) {
        SelectionScopeRpcQuery query = new SelectionScopeRpcQuery();
        query.setChannelId(channelId);
        query.setSpuIds(spuIds);
        return query;
    }
}
