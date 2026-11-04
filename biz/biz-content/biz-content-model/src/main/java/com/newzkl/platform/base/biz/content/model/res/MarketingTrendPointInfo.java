package com.newzkl.platform.base.biz.content.model.res;

import com.newzkl.platform.base.common.ddd.model.dto.BaseInfo;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 营销热度趋势点
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class MarketingTrendPointInfo extends BaseInfo {

    /**
     * 趋势日期
     */
    private LocalDate date;

    /**
     * 相关视频数
     */
    private Long awemeCount;
}
