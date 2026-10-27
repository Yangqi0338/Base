package com.newzkl.platform.base.biz.order.facade.model.order;

import lombok.Data;

/**
 * 交易单关系
 * @author KC
 */
@Data
public class OrderRelationVO {
    /**
     * 交易单ID
     */
    private Long id;
    /**
     * 渠道商ID channel_id
     */
    private Long channelId;
    /**
     * 供应商ID supplier_id
     */
    private Long accountId;
}
