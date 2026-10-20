package com.newzkl.platform.base.biz.account.domain.adapt.api;

import lombok.Data;

import java.io.Serializable;

/**
 * 支付结果出站出参
 *
 * @author KC
 */
@Data
public class PayResultDTO implements Serializable {

    /**
     * 支付二维码
     */
    private String qrCode;

    /**
     * 支付渠道
     */
    private String payChannel;

    /**
     * 原始支付报文
     */
    private String rawPayload;
}
