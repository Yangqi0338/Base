package com.newzkl.platform.base.biz.content.model.dto;

import com.newzkl.platform.base.biz.content.model.res.MarketingHotspotInfo;
import com.newzkl.platform.base.biz.content.model.res.MarketingTrendPointInfo;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.content.MarketingEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.util.List;

/**
 * 蝉妈妈营销日历内部传输对象
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class MarketingChanmamaCalendarDTO extends BaseDTO {

    /**
     * 节点开始日期
     */
    private LocalDate day;

    /**
     * 节点结束日期
     */
    private LocalDate endDay;

    /**
     * 节点类型
     */
    private MarketingEnum.FestivalType festivalType;

    /**
     * 节点日期范围文案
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

    /**
     * 单日热点列表
     */
    private List<MarketingHotspotInfo> dayDetail;

    /**
     * 当前周期趋势
     */
    private List<MarketingTrendPointInfo> dayTrend;

    /**
     * 去年同期趋势
     */
    private List<MarketingTrendPointInfo> lastYearTrends;
}
