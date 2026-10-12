package com.newzkl.platform.base.biz.order.model.vo;

import lombok.Data;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;

import java.io.Serializable;

/**
 * 退货信息拓展
 * @author sijiwang
 */
@Data
public class RefundExt implements Serializable {
    /**
     * 申请说明
     */
    private String remark;
    /**
     * 物流公司名称
     */
    private String freightCompanyName;
    /**
     * 店铺名称
     */
    private String storeName;
    /**
     * 店铺头像
     */
    private String storeHead;
    /**
     * 订单关闭原因
     */
    private String closeReason;
    /**
     * 供应商名称
     */
    private String supplierName;
    /**
     * 外部售后地址
     */
    private String outRefundAddress;
    /**
     * 拒绝原因
     */
    private String refuseReason;
    /**
     * 来源订单状态
     */
    private OrderEnum.State fromOrderState;
}
