package com.newzkl.platform.base.biz.content.model.req;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.io.Serializable;

/**
 * 视频新增/修改入参
 *
 * @author KC
 */
@Data
public class VideoReq extends BaseReq {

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
     * 发布人id
     */
    private Long issuerId;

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
     * 是否显示
     *
     * @ext 0-不显示, 1-显示
     */
    private CommonEnum.YesOrNo isVisible;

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
     * 门店商品记录ID
     */
    private Long goodsId;
}
