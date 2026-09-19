package com.newzkl.platform.base.biz.course.domain.adapt.api;

import lombok.Data;

import java.io.Serializable;

/**
 * 支付结果出站出参
 *
 * <p>迁移自旧 {@code com.zkl.scm.finance.rpc.model.res.PayBaseResult}/{@code HuiFuPayRes}。
 * 源判 {@code instanceof HuiFuPayRes} 取 {@code qr_code}, 本域收敛为
 * {@code qrCode}/{@code payInfo} 按支付场景二选一非空即拉起成功。</p>
 *
 * @author KC
 */
@Data
public class PayResultDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 支付二维码(旧 {@code HuiFuPayRes.qr_code})
     *
     * <p>扫码支付场景 (支付宝正扫等)</p>
     */
    private String qrCode;

    /**
     * 小程序支付拉起参数(旧 {@code HuiFuPayRes.pay_info})
     *
     * <p>微信小程序场景, 前端取此报文拉起 wx.requestPayment; 与 {@code qrCode} 二选一非空</p>
     */
    private String payInfo;

    /**
     * 支付渠道
     */
    private String payChannel;

    /**
     * 原始支付报文
     */
    private String rawPayload;
}
