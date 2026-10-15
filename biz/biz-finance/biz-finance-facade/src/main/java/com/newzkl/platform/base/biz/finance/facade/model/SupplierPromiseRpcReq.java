package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 供应商保证金动账入参
 *
 * <p>保证金审核通过充值、保证金超出部分退回收益账户共用</p>
 *
 * @author KC
 */
@Data
public class SupplierPromiseRpcReq implements Serializable {

    /**
     * 供应商账号ID
     */
    @NotNull(message = "供应商ID不能为空")
    private Long supplierId;

    /**
     * 动账金额
     * @ext 充值为充值额, 退回为退回额
     */
    private Money amount;

    /**
     * 按供应商与金额构造保证金动账入参
     *
     * @param supplierId 供应商账号ID
     * @param amount     动账金额
     * @return 供应商保证金动账入参
     */
    public static SupplierPromiseRpcReq of(Long supplierId, Money amount) {
        SupplierPromiseRpcReq req = new SupplierPromiseRpcReq();
        req.setSupplierId(supplierId);
        req.setAmount(amount);
        return req;
    }
}
