package com.newzkl.platform.base.biz.order.model.req;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 结算类型明细查询入参
 *
 * 
 *
 * @author KC
 */
@Data
public class SettleTypeListReq {
    /**
     * 结算单ID
     */
    @NotNull
    private Long settleRecordId;
    /**
     * 类型 0 商品 1 运费 2 售后冲正
     */
    @NotNull
    private Integer type;
}
