package com.newzkl.platform.base.biz.finance.model.pay.res;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 商品位购买订单信息
 *
 * <p>支付单 {@code order_info} 快照: 三方支付回调按购买数量加商品位额度, 不依赖套餐目录</p>
 */
@Data
public class GoodsSeatOrderInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 商品位名称
     */
    private String seatPackageName;

    /**
     * 购买单价 (元)
     */
    private Money purchasePrice;

    /**
     * 购买数量 (个)
     */
    private Integer purchaseNum;

    /**
     * 套餐 ID (0 或空表示自定义数量购买)
     */
    private Long packageId;

    /**
     * 套餐基础额度 (个)
     */
    private Long baseQuota;

    /**
     * 套餐赠送额度 (个)
     */
    private Long giftQuota;

    /**
     * 基础额度有效期小时数 (null 表示永久有效)
     */
    private Integer baseValidityHours;

    /**
     * 赠送额度有效期小时数 (null 表示永久有效)
     */
    private Integer giftValidityHours;

    /**
     * 赠送额度有效期小时数
     * @ext 历史支付快照字段, 仅回调兜底; 新快照写入 giftValidityHours
     */
    private Integer validityHours;

    /**
     * 购买单号
     * @ext 与支付单 orderNo 一致, 回调按此确认购买记录
     */
    private String purchaseNo;

    /**
     * 购买人昵称快照
     * @ext 下单时从登录上下文获取, 允许为空
     */
    private String buyerNickname;
}
