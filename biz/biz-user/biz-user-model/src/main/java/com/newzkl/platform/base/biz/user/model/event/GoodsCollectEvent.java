package com.newzkl.platform.base.biz.user.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 门店商品收藏成功事件
 *
 * <p>收藏动作保存成功后由用户域发布, 取消收藏不投递; 负载自包含统计三要素
 * (收藏记录主键 + 归属门店/渠道商 + 收藏时间), 消费侧零反查</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class GoodsCollectEvent implements Serializable {

    /**
     * 收藏记录主键(业务事实主键)
     */
    private Long collectId;

    /**
     * 归属门店id
     */
    private Long storeId;

    /**
     * 归属渠道商账号id
     */
    private Long channelId;

    /**
     * 收藏商品 SPU id
     */
    private Long spuId;

    /**
     * 收藏商品 SKU id
     */
    private Long skuId;

    /**
     * 收藏人会员账号id
     */
    private Long accountId;

    /**
     * 收藏时间(业务真实发生时刻)
     */
    private LocalDateTime occurredAt;
}
