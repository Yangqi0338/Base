package com.newzkl.platform.base.biz.finance.model.pay.vo;

import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 支付凭证
 *
 * <p>首次拉起三方受理成功时留存的支付参数快照, 序列化为 JSON 落 {@code payment.pay_info},
 * 供同一支付单重新支付时原样回放。</p>
 *
 * <p>汇付按 {@code req_seq_id} 幂等, 同一支付单号二次调用 jspay 只会返回
 * {@code 20000000 重复交易}, 且无「重取 url」接口, 故重发只能回放本对象。</p>
 *
 * <p>微信小程序与微信网页/支付宝的返回体系不同, {@link #payInfo} 与 {@link #qrCode}
 * 两套字段须同时留存, 回放时由 {@link #tradeType} 决定下发哪一个。</p>
 *
 * @author KC
 */
@Data
public class PaymentCredentialVO implements Serializable {

    /**
     * 支付渠道类型
     *
     * <p>回放时的唯一判别依据: {@code T_MINIAPP} 下发 {@link #payInfo},
     * 其余 (如 {@code T_NATIVE} / {@code A_NATIVE}) 下发 {@link #qrCode}</p>
     */
    private HuifuEnum.HuiFuTradeType tradeType;

    /**
     * 微信小程序拉起参数
     *
     * <p>汇付 {@code pay_info} 原样留存, 内容为微信 {@code requestPayment} 所需的
     * JSON 串 (timeStamp / package / paySign / appId / signType / nonceStr);
     * 仅 {@code T_MINIAPP} 有值, 其余支付方式为空</p>
     */
    private String payInfo;

    /**
     * 扫码支付链接
     *
     * <p>汇付 {@code qr_code} 原样留存, 是支付链接而非图片, 由前端本地转二维码;
     * 仅 {@code T_NATIVE} / {@code A_NATIVE} 等正扫方式有值, 小程序为空</p>
     */
    private String qrCode;

    /**
     * 三方交易号
     *
     * <p>汇付全局流水号 {@code hf_seq_id}; 回放时可回退取支付单上的
     * {@code tripartite_trade_no}</p>
     */
    private String tripartiteNo;

    /**
     * 下单金额
     *
     * <p>与 {@code HuiFuPayRes.tradeAmount} 同口径, 单位为元</p>
     */
    private Double tradeAmount;

    /**
     * 凭证生成时刻
     *
     * <p>预留给将来按凭证维度计时; 当前回放的有效期以支付单的
     * {@code cancel_time} 为界, 不使用本字段</p>
     */
    private LocalDateTime voucherAt;
}
