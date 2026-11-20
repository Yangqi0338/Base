package com.newzkl.platform.base.biz.content.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 文章跨域视图
 *
 * <p>只暴露引用文章所需的最小字段, 屏蔽分类、海报与发布人等内容域内部信息</p>
 *
 * @author KC
 */
@Data
public class ArticleRpcVO implements Serializable {

    /**
     * 文章ID
     */
    private Long id;

    /**
     * 文章标题
     */
    private String title;

    /**
     * 文章内容
     * @ext 富文本HTML
     */
    private String content;

    /**
     * 封面图URL
     */
    private String coverImage;

    /**
     * 是否显示
     * @ext true-显示, false-隐藏
     */
    private Boolean visible;
}
