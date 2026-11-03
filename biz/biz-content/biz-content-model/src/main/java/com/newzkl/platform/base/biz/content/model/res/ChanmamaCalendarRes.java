package com.newzkl.platform.base.biz.content.model.res;

import lombok.Data;

import java.io.Serializable;

/**
 * 蝉妈妈营销日历节点
 *
 * @author KC
 */
@Data
public class ChanmamaCalendarRes implements Serializable {

    /**
     * 节点开始时间
     * @ext 秒级时间戳
     */
    private Long day;

    /**
     * 节点结束时间
     * @ext 秒级时间戳, 单日节点与 day 相同
     */
    private Long endDay;

    /**
     * 节点类型
     * @ext 1 节日, 2 节气, 3 活动, 4 营销节点
     */
    private Integer festivalType;

    /**
     * 节点日期范围文案
     * @ext 单日节点为空串
     */
    private String rangeText;

    /**
     * 是否展示飙升标签
     * @ext 0 否, 1 是
     */
    private Integer showSurgeTag;

    /**
     * 节点标题
     */
    private String title;
}
