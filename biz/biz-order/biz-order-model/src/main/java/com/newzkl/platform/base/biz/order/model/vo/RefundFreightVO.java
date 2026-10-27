package com.newzkl.platform.base.biz.order.model.vo;

import lombok.Data;

/**
 * @author KC
 *  客户退货物流值对象
 * @date
 */
@Data
public class RefundFreightVO {
    private Long refundId;
    private String freightCompanyName;
    private String freightNo;
    /**
     * 申请说明
     */
    private String remark;
    /**
     * 申请图片
     */
    private String images;
}
