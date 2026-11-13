package com.newzkl.platform.base.biz.finance.model.purse.req;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 供应商购买算力套餐请求
 *
 * <p>一次购买固定 1 份套餐；算力额度直接取套餐配置，不再按金额比例换算</p>
 */
@Data
public class SupplierPurchaseComputingPackageReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 供应商ID
     */
    private Long supplierId;

    /**
     * 支付方式
     */
    @NotNull(message = "支付方式不能为空")
    private PaymentEnum.PayType payType;

    /**
     * 算力套餐ID
     */
    @NotNull(message = "算力套餐不能为空")
    private Long computingPackageId;
}
