package com.newzkl.platform.base.biz.store.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 门店开业事件
 *
 * <p>仅在首次保存新门店后投递，用于下游统计门店历史存量</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class StoreOpenedEvent implements Serializable {

    /** 门店主键 */
    private Long storeId;

    /** 门店所属渠道商账号 */
    private Long channelId;

    /** 业务真实发生时间(门店开业时刻) */
    private LocalDateTime occurredAt;
}
