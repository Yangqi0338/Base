package com.newzkl.platform.base.biz.content.model.vo;

import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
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
     * 素材ID
     */
    private Long materialId;

    /**
     * 视频名称
     */
    private String name;

    /**
     * 素材描述快照
     */
    private String description;

    /**
     * 渠道展示商品名快照
     */
    private String spuName;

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

    /**
     * 视频类型
     */
    private VideoEnum.Type type;

    /**
     * 门店商品详情
     *
     * @ext 仅商品视频按关联门店商品记录查询命中时返回
     */
    private StoreGoodsDetailRpcVO storeGoods;
}
