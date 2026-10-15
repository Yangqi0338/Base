package com.newzkl.platform.base.biz.goods.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 审核通过商品 ID 游标分页查询入参
 *
 * @author KC
 */
@Data
public class SpuCursorRpcQuery implements Serializable {

    /**
     * 上一页最后一个商品 ID
     *
     * @ext 首页传 0, 为空按 0 处理
     */
    private Long lastSpuId;

    /**
     * 单页条数
     *
     * @ext 超过 200 按 200 处理, 为空或非正数按 200 处理
     */
    private Integer size;

    /**
     * 按游标与单页条数构造
     *
     * @param lastSpuId 上一页最后一个商品 ID
     * @param size 单页条数
     * @return 查询入参
     */
    public static SpuCursorRpcQuery of(Long lastSpuId, Integer size) {
        SpuCursorRpcQuery query = new SpuCursorRpcQuery();
        query.setLastSpuId(lastSpuId);
        query.setSize(size);
        return query;
    }
}
