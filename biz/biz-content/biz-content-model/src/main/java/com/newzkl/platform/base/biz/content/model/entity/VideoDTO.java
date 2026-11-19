package com.newzkl.platform.base.biz.content.model.entity;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 视频领域实体
 *
 * @author KC
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VideoDTO extends BaseDTO {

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
     * 分享次数
     */
    private Integer shareNum;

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
     * 是否显示:0-不显示,1-显示
     */
    private CommonEnum.YesOrNo isVisible;

    /**
     * 点赞数
     */
    private Integer likeNum;

    /**
     * 视频类型
     */
    private VideoEnum.Type type;

    /**
     * 素材ID
     */
    private Long materialId;

    /**
     * 供应商ID
     */
    private Long supplierId;

    /**
     * 平台商品ID
     */
    private Long spuId;

    /**
     * 视频关联状态
     */
    private VideoEnum.State state;

    /**
     * 门店商品记录ID（storeGoodsId）
     */
    private Long goodsId;
}
