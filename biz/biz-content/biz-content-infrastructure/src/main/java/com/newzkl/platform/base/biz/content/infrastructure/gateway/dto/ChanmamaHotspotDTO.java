package com.newzkl.platform.base.biz.content.infrastructure.gateway.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 蝉妈妈单日热点响应
 *
 * @author KC
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ChanmamaHotspotDTO {

    /**
     * 热点创建时间
     * @ext 秒级时间戳
     */
    private Long createTime;

    /**
     * 热点内部类型
     */
    private Integer hotInnerType;

    /**
     * 热度值
     */
    private Long hotScore;

    /**
     * 热点类型
     */
    private Integer hotType;

    /**
     * 展示序号
     */
    private Integer index;

    /**
     * 是否 AI 推荐
     */
    private Integer isAiRecommend;

    /**
     * 是否平台热榜热点
     */
    private Integer isHot;

    /**
     * 是否去年同期热点
     */
    private Integer isLastYearHotspot;

    /**
     * 是否新热点
     */
    private Integer isNew;

    /**
     * 热点排期标识
     */
    private String rk;

    /**
     * 热点标题
     */
    private String title;
}
