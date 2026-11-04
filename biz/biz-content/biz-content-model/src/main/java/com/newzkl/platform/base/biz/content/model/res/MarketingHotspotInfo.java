package com.newzkl.platform.base.biz.content.model.res;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseInfo;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 营销单日热点
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class MarketingHotspotInfo extends BaseInfo {

    /**
     * 热点标题
     */
    private String title;

    /**
     * 热度值
     */
    private Long hotScore;

    /**
     * 展示序号
     */
    private Integer index;

    /**
     * 是否推荐热点
     */
    private CommonEnum.YesOrNo recommend;

    /**
     * 是否平台热点
     */
    private CommonEnum.YesOrNo platformHot;

    /**
     * 是否去年同期热点
     */
    private CommonEnum.YesOrNo lastYearHot;

    /**
     * 是否新热点
     */
    private CommonEnum.YesOrNo newHot;
}
