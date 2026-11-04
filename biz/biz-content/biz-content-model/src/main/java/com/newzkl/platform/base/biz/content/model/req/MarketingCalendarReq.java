package com.newzkl.platform.base.biz.content.model.req;

import lombok.Data;

import java.io.Serializable;

/**
 * 蝉妈妈营销日历查询入参
 *
 * @author KC
 */
@Data
public class MarketingCalendarReq implements Serializable {

    /**
     * 开始日期
     * @ext 格式 yyyy-MM-dd
     */
    private String startTime;

    /**
     * 结束日期
     * @ext 格式 yyyy-MM-dd
     */
    private String endTime;
}
