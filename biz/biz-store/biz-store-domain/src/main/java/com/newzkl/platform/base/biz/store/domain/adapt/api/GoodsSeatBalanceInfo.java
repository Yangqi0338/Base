package com.newzkl.platform.base.biz.store.domain.adapt.api;

import lombok.Data;

/**
 * 渠道商商品位账户余额快照
 *
 * <p>商品位账户复用资金账户金额列装个数, 口径为 1 分 = 1 席; 与
 * {@code /seatPackage/seatPackageStoreVO} 一致: 总数取累计入账, 剩余取当前余额。</p>
 *
 * @author KC
 */
@Data
public class GoodsSeatBalanceInfo {

    /**
     * 商品席位总数 (累计入账, 个)
     */
    private Integer total;

    /**
     * 剩余商品席位 (当前余额, 个)
     */
    private Integer left;
}
