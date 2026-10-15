package com.newzkl.platform.base.biz.finance.facade.model;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 供应商商品位变动入参
 *
 * <p>供应商提交SPU审核扣减商品位、审核未通过返还商品位共用, 以SPU编码关联变动记录</p>
 *
 * @author KC
 */
@Data
public class SupplierGoodsSeatRpcReq implements Serializable {

    /**
     * 供应商账号ID
     */
    @NotNull(message = "供应商ID不能为空")
    private Long supplierId;

    /**
     * SPU编码
     * @ext 记入变动记录的关联业务键
     */
    private String spuCode;

    /**
     * 按供应商与SPU构造商品位变动入参
     *
     * @param supplierId 供应商账号ID
     * @param spuCode    SPU编码
     * @return 供应商商品位变动入参
     */
    public static SupplierGoodsSeatRpcReq of(Long supplierId, String spuCode) {
        SupplierGoodsSeatRpcReq req = new SupplierGoodsSeatRpcReq();
        req.setSupplierId(supplierId);
        req.setSpuCode(spuCode);
        return req;
    }
}
