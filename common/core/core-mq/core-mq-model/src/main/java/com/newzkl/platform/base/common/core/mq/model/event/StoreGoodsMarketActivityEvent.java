package com.newzkl.platform.base.common.core.mq.model.event;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 市场渠道选品 SPU 行的业务活动
 */
@Data
public class StoreGoodsMarketActivityEvent {

    /**
     * 渠道选品记录 ID
     */
    private Long storeGoodsId;
    /**
     * 选品所属市场 ID
     */
    private Long marketId;
    /**
     * 实际上架时间
     */
    private LocalDateTime occurredAt;
}
