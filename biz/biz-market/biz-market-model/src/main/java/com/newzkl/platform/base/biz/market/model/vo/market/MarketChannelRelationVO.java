package com.newzkl.platform.base.biz.market.model.vo.market;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 市场与渠道商的关联关系。
 */
@Data
public class MarketChannelRelationVO {

    /** 渠道商 ID */
    private Long channelId;

    /** 渠道商名称 */
    private String channelName;

    /** 渠道商头像 */
    private String headImg;

    /** 当前是否绑定市场 */
    private boolean bound;

    /** 当前绑定关系 ID */
    private Long bindId;

    /** 当前绑定时间 */
    private LocalDateTime bindTime;

    /** 最近解绑时间 */
    private LocalDateTime debindTime;
}
