package com.newzkl.platform.base.biz.content.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 文章跨域查询入参
 *
 * @author KC
 */
@Data
public class ArticleRpcQuery implements Serializable {

    /**
     * 文章ID
     */
    @NotNull
    private Long id;

    /**
     * 按文章ID构造查询入参
     *
     * @param id 文章ID
     * @return 文章跨域查询入参
     */
    public static ArticleRpcQuery of(Long id) {
        ArticleRpcQuery query = new ArticleRpcQuery();
        query.setId(id);
        return query;
    }
}
