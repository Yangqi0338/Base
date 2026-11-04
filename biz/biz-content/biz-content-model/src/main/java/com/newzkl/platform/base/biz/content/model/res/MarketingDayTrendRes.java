package com.newzkl.platform.base.biz.content.model.res;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 蝉妈妈单日营销热度趋势
 *
 * @author KC
 */
@Data
public class MarketingDayTrendRes implements Serializable {

    /**
     * 当前周期趋势
     */
    private List<MarketingTrendPointRes> trends;

    /**
     * 去年同期趋势
     */
    private List<MarketingTrendPointRes> lastYearTrends;
}
