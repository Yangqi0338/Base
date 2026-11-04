package com.newzkl.platform.base.biz.content.model.dto;

import com.newzkl.platform.base.biz.content.model.res.MarketingTrendPointInfo;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 营销趋势内部传输对象
 *
 * @author KC
 */
@Data
public class MarketingTrendDTO implements Serializable {

    /**
     * 当前周期趋势
     */
    private List<MarketingTrendPointInfo> trends;

    /**
     * 去年同期趋势
     */
    private List<MarketingTrendPointInfo> lastYearTrends;
}
