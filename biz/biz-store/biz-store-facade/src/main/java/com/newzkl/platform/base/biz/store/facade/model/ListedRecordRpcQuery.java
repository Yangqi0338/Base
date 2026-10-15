package com.newzkl.platform.base.biz.store.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 商品已上架铺货记录查询入参
 *
 * @author KC
 */
@Data
public class ListedRecordRpcQuery implements Serializable {

    /**
     * 商品ID列表
     */
    private List<Long> spuIds;

    /**
     * 返回条数上限
     *
     * @ext 超过 200 按 200 处理
     */
    private Integer limit;

    /**
     * 按商品ID列表与条数上限构造
     *
     * @param spuIds 商品ID列表
     * @param limit 返回条数上限
     * @return 查询入参
     */
    public static ListedRecordRpcQuery of(List<Long> spuIds, Integer limit) {
        ListedRecordRpcQuery query = new ListedRecordRpcQuery();
        query.setSpuIds(spuIds);
        query.setLimit(limit);
        return query;
    }
}
