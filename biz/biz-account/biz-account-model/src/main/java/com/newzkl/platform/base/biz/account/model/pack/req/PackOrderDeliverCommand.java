package com.newzkl.platform.base.biz.account.model.pack.req;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 入会礼包订单发货入参
 *
 * @author KC
 */
@Data
public class PackOrderDeliverCommand implements Serializable {

    /**
     * 礼包订单ID
     */
    @NotNull
    private Long packOrderId;

    /**
     * 物流公司
     */
    @NotEmpty
    private String freightCompany;

    /**
     * 物流单号
     */
    @NotEmpty
    private String freightCode;
}
