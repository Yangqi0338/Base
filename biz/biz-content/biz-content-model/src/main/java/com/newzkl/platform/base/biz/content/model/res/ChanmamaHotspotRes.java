package com.newzkl.platform.base.biz.content.model.res;

import lombok.Data;

import java.io.Serializable;

/**
 * 蝉妈妈单日热点
 *
 * @author KC
 */
@Data
public class ChanmamaHotspotRes implements Serializable {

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
     * @ext 0 否, 1 是
     */
    private Integer isAiRecommend;

    /**
     * 是否平台热榜热点
     * @ext 0 否, 1 是
     */
    private Integer isHot;

    /**
     * 是否去年同期热点
     * @ext 0 否, 1 是
     */
    private Integer isLastYearHotspot;

    /**
     * 是否新热点
     * @ext 0 否, 1 是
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
