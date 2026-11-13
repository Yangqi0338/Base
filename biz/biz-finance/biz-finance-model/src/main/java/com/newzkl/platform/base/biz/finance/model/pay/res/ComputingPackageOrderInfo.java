package com.newzkl.platform.base.biz.finance.model.pay.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 算力套餐购买订单信息
 *
 * <p>支付单 {@code order_info} 快照: 三方支付回调按套餐额度入算力账户, 不依赖套餐目录与兑换比例</p>
 */
@Data
public class ComputingPackageOrderInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 套餐 ID
     */
    private Long packageId;

    /**
     * 套餐名称
     */
    private String packageName;

    /**
     * 套餐现价 (元)
     */
    private Money purchasePrice;

    /**
     * 基础额度 (算力)
     */
    private Long baseQuota;

    /**
     * 赠送额度 (算力)
     */
    private Long giftQuota;

    /**
     * 赠送额度有效期小时数 (null 表示永久有效)
     */
    private Integer validityHours;
}
