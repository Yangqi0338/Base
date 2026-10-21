package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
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

    /**
     * 申请平台介入原因
     */
    private String platformApplyReason;

    /**
     * 平台裁决结果
     *
     * @ext YES 通过(供应商原因, 退款) / NO 驳回(渠道商原因); null 表示未裁决, 裁决后不可再次申请介入
     */
    private CommonEnum.YesOrNo platformResult;

    /**
     * 平台裁决说明
     */
    private String platformReason;
}
