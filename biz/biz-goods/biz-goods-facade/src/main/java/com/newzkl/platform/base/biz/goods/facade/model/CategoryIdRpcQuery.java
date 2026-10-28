package com.newzkl.platform.base.biz.goods.facade.model;

import lombok.Data;

import java.io.Serializable;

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
    private Long categoryId;

    /**
     * 按分类主键构造
     *
     * @param categoryId 分类主键
     * @return 查询入参
     */
    public static CategoryIdRpcQuery of(Long categoryId) {
        CategoryIdRpcQuery query = new CategoryIdRpcQuery();
        query.setCategoryId(categoryId);
        return query;
    }
}
