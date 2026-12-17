package com.newzkl.platform.base.biz.store.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 渠道商选品事件
 *
 * <p>上链存证节点 GOODS_DISTRIBUTION 数据来源: 渠道商选品(铺货)新落商品级行后发布,
 * 重复铺货同铺货行不发布。{@code distributionId} 为铺货记录主键(store_goods.id, 商品级行),
 * 上链幂等键随之天然唯一; {@code occurredAt} 由发送端打戳(业务发生时刻)。</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class GoodsDistributionEvent implements Serializable {

    /**
     * 铺货记录主键(商品级行, 即上链 bizNo)
     */
    private Long distributionId;

    /**
     * 渠道商账号(存证归属)
     */
    private Long channelId;

    /**
     * 业务真实发生时间(选品落库时刻)
     */
    private LocalDateTime occurredAt;
}
