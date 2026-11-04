package com.newzkl.platform.base.biz.content.model.res;

import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 营销热度趋势点
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class MarketingTrendPointRes extends BaseRes {

    /**
     * 趋势日期
     * @ext 格式 yyyy-MM-dd
     */
    private String date;

    /**
     * 相关视频数
     */
    private Long awemeCount;
}
