package com.newzkl.platform.base.common.core.mq.model.event;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 市场目录关系变更
 */
@Data
public class MarketCatalogChangedEvent {

    /**
     * 市场目录关系类型
     */
    public enum Relation { GOODS, SUPPLIER }

    /**
     * 市场 ID
     */
    private Long marketId;
    /**
     * 发生变更的关系类型
     */
    private Relation relation;
    /**
     * 新增的商品或供应商账号 ID 列表
     */
    private List<Long> addedIds;
    /**
     * 移除的商品或供应商账号 ID 列表
     */
    private List<Long> removedIds;
    /**
     * 目录变更时间
     */
    private LocalDateTime occurredAt;
}
