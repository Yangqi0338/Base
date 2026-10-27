package com.newzkl.platform.base.biz.order.model.req;

import lombok.Data;

import jakarta.validation.constraints.NotNull;

/**
 * @author KC
 * 
 * @date
 */
@Data
public class DeliverCodeCommand {

    private Long id;
    /**
     * 快递公司名称
     *
     * <p>值域为快递公司编码表 (见 {@code /sale/order/logisticsCompanies}), 也允许直接传编码;
     * 由 domain 归一到编码表官方名称, 识别不出的名称直接报错</p>
     */
    @NotNull
    private String expressCompanyName;
    /**
     * 快递单号
     */
    @NotNull
    private String expressNo;
    /**
     * 发货手机号: 顺丰快递需填写
     */
    private String expressMobile;
}
