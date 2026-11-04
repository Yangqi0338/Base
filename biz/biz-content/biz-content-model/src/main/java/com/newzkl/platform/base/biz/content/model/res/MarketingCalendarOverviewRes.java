package com.newzkl.platform.base.biz.content.model.res;

import com.newzkl.platform.base.common.ddd.model.enums.content.MarketingEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 营销日历聚合出参
 *
 * @author KC
 */
@Data
public class MarketingCalendarOverviewRes implements Serializable {

    /**
     * 当前账号关注的节点类型
     * @ext 无关注时返回全部枚举
     */
    private List<MarketingEnum.FestivalType> festivalTypes;

    /**
     * 营销日历列表
     */
    private List<MarketingCalendarRes> list;
}
