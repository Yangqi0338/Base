package com.newzkl.platform.base.biz.content.model.res;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MarketingEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 营销日历节点
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class MarketingCalendarRes extends BaseRes {

    /**
     * 节点开始日期
     * @ext 格式 yyyy-MM-dd
     */
    private String day;

    /**
     * 节点结束日期
     * @ext 格式 yyyy-MM-dd, 单日节点与 day 相同
     */
    private String endDay;

    /**
     * 节点类型
     */
    private MarketingEnum.FestivalType festivalType;

    /**
     * 节点类型描述
     */
    private String festivalTypeDesc;

    /**
     * 节点日期范围文案
     * @ext 单日节点为空串
     */
    private String rangeText;

    /**
     * 是否展示飙升标签
     */
    private CommonEnum.YesOrNo surge;

    /**
     * 节点标题
     */
    private String title;
}
