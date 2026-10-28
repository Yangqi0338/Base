package com.newzkl.platform.base.biz.content.model.video.res;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 视频出参
 *
 * <p>{@code id} / {@code creatorId} / {@code creatorName} / {@code createTime} 由 {@code BaseRes} 提供,
 * 其中 {@code creatorName} 由 {@code executor} 经 {@code @JsonUnwrapped} 平展, 本类不得重复声明。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class VideoRes extends BaseRes implements Serializable {

    /**
     * 视频名称
     */
    private String name;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 创建人ID
     */
    private Long creatorId;

    private String creatorName;
    /**
     * 视频地址
     */
    private String videoUrl;

    /**
     * 视频封面地址
     */
    private String videoCoverUrl;

    /**
     * 分类名称
     */
    private String categoryName;

    /**
     * 发布人id
     */
    private Long issuerId;

    /**
     * 发布人
     */
    private String issuer;

    /**
     * 是否显示:0-不显示,1-显示
     */
    private CommonEnum.YesOrNo isVisible;

    /**
     * 是否已关注发布人
     */
    private Boolean isFollowed;

    /**
     * 是否已点赞
     */
    private Boolean isLike;

    /**
     * 分享次数
     */
    private Integer shareNum;

    /**
     * 点赞数
     */
    private Integer likeNum;

    /**
     * 发布人头像
     */
    private String issuerImg;
}
