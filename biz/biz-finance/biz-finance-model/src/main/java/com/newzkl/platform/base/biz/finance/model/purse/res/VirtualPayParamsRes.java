package com.newzkl.platform.base.biz.finance.model.purse.res;

import lombok.Data;

/**
 * 虚拟支付下单参数
 *
 * <p>各字段原样传给 {@code wx.requestVirtualPayment}; signData 须以 string 形式
 * 整体传入且不得改动 (paySig/signature 均对该串计算)</p>
 *
 * @author noah
 */
@Data
public class VirtualPayParamsRes {

    /**
     * 支付参数串
     *
     * @ext 含 offerId/buyQuantity/env/currencyType/mode/productId/goodsPrice/outTradeNo/attach
     */
    private String signData;

    /**
     * 支付签名 paySig
     */
    private String paySig;

    /**
     * 用户态签名 signature
     */
    private String signature;

    /**
     * 业务订单号
     *
     * <p>后端生成, 供客服对账与查询, 前端无需使用</p>
     */
    private String outTradeNo;

    /**
     * 支付环境
     *
     * @ext 0 现网, 1 沙箱, 与 signData 内 env 一致
     */
    private Integer env;
}
