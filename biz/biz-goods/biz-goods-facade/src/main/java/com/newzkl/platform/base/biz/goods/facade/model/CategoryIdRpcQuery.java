package com.newzkl.platform.base.biz.goods.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 分类子树查询入参
 *
 * @author KC
 */
@Data
public class CategoryIdRpcQuery implements Serializable {

    /**
     * 分类主键
     *
     * @ext 为空返回空列表
     */
    private List<Long> categoryIdList;

    /**
     * 按分类主键构造
     *
     * @param categoryIdList 分类主键
     * @return 查询入参
     */
    public static CategoryIdRpcQuery of(List<Long> categoryIdList) {
        CategoryIdRpcQuery query = new CategoryIdRpcQuery();
        query.setCategoryIdList(categoryIdList);
        return query;
    }
}
