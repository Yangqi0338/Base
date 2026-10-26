package com.newzkl.platform.base.biz.content.model.video.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 推荐视频视图对象
 *
 * @author KC
 */
@Data
public class RecommendVideoVO implements Serializable {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 视频名称
     */
    private String name;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 视频地址
     */
    private String videoUrl;

    /**
     * 视频封面地址
     */
    private String videoCoverUrl;

    /**
     * 发布人id
     */
    private Long issuerId;

    /**
     * 发布人头像
     */
    private String issuerImg;

    /**
     * 发布人
     */
    private String issuer;

    /**
     * 是否已关注发布人
     */
    private Boolean isFollowed;

    /**
     * 分享次数
     */
    private Integer shareNum;

    /**
     * 点赞数
     */
    private Integer likeNum;

    /**
     * 是否已点赞
     */
    private Boolean isLike;
}
