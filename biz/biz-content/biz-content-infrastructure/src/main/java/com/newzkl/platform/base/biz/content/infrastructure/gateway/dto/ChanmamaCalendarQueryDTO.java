package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 蝉妈妈营销日历查询参数
 *
 * @author KC
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ChanmamaCalendarQueryDTO {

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
