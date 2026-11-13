package com.newzkl.platform.base.biz.finance.model.purse.req;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 区块链套餐购买请求
 *
 * <p>供应商与渠道商共用: 购买上链次数套餐, 余额支付扣营销金(供应商)/采购金(渠道商),
 * 或走微信/支付宝三方支付。购买账号ID由入口侧取当前登录账号回填, 客户端不传</p>
 */
@Data
public class BlockchainPackagePurchaseReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 购买账号ID (入口侧回填当前登录账号)
     */
    private Long accountId;

    /**
     * 支付方式
     */
    @NotNull(message = "支付方式不能为空")
    private PaymentEnum.PayType payType;

    /**
     * 上链次数套餐 ID
     */
    @NotNull(message = "套餐不能为空")
    private Long packageId;
}
