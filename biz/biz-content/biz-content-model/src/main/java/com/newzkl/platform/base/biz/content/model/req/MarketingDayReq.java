package com.newzkl.platform.base.biz.content.model.req;

import lombok.Data;

import java.io.Serializable;

/**
 * 蝉妈妈单日热点查询入参
 *
 * @author KC
 */
@Data
public class MarketingDayReq implements Serializable {

    /**
     * 节点日期
     * @ext 格式 yyyy-MM-dd
     */
    private String day;

    /**
     * 节点标题
     * @ext 与营销日历项 title 一致
     */
    private String title;

    /**
     * 节点类型
     * @ext 1 节日, 2 节气, 3 活动, 4 营销节点
     */
    private Integer festivalType;
}
