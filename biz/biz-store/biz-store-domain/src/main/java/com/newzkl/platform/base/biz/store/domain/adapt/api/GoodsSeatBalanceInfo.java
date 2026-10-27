package com.newzkl.platform.base.biz.store.domain.adapt.api;

import lombok.Data;

/**
 * 渠道商商品位账户余额快照
 *
 * @author KC
 */
@Data
public class GoodsSeatBalanceInfo {

    /**
     * 商品席位总数
     */
    private Integer total;

    /**
     * 剩余商品席位
     */
    private Integer left;
}
