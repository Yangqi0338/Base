package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 蝉妈妈营销日历节点响应
 *
 * @author KC
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ChanmamaCalendarItemDTO {

    /**
     * 节点开始时间
     * @ext 秒级时间戳
     */
    private Long day;

    /**
     * 节点结束时间
     * @ext 秒级时间戳
     */
    private Long endDay;

    /**
     * 节点类型
     */
    private Integer festivalType;

    /**
     * 节点日期范围文案
     */
    private String rangeText;

    /**
     * 是否展示飙升标签
     */
    private Integer showSurgeTag;

    /**
     * 节点标题
     */
    private String title;
}
