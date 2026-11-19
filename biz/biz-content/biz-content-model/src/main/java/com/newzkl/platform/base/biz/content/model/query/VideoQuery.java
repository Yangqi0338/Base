package com.newzkl.platform.base.biz.content.model.query;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.VideoEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;

/**
 * 视频查询入参
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class VideoQuery extends BizPageQuery implements Serializable {

    /**
     * 视频名称
     */
    private String name;

    /**
     * 分类ID
     */
    private Long categoryId;

    /**
     * 是否显示
     *
     * @ext 0-不显示, 1-显示
     */
    private CommonEnum.YesOrNo isVisible;

    /**
     * 限制查询数量
     */
    private Integer limit;

    /**
     * 是否随机排序
     */
    private Boolean random;

    /**
     * 视频列表包含自己
     */
    private Boolean oneself;

    /**
     * 发布人ID集合
     */
    private List<Long> issuerIds;

    public void setIssuerId(Long issuerId){
        this.issuerIds = doWrapperList(this.issuerIds, issuerId);
    }

    /**
     * 当前登录账号 ID
     */
    private Long notAccountId;

    /**
     * 商品id
     */
    private Long goodsId;

    /**
     * 视频类型
     */
    private VideoEnum.Type type;

    /**
     * 素材id
     */
    private Long materialId;

    /**
     * 平台商品ID
     */
    private Long spuId;

    /**
     * 视频关联状态
     */
    private VideoEnum.State state;
}
