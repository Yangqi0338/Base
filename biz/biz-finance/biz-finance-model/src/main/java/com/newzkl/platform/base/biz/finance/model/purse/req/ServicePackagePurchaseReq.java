package com.newzkl.platform.base.biz.finance.model.purse.req;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 供应商购买服务套餐请求
 *
 * @author KC
 */
@Data
public class ServicePackagePurchaseReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 供应商ID
     */
    private Long supplierId;

    /**
     * 服务套餐ID
     */
    @NotNull(message = "服务套餐不能为空")
    private Long packageId;

    /**
     * 支付方式
     */
    @NotNull(message = "支付方式不能为空")
    private PaymentEnum.PayType payType;
}
