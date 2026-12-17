package com.newzkl.platform.base.biz.finance.model.xpay;

import cn.hutool.core.annotation.Alias;
import lombok.Data;

/**
 * 微信虚拟支付道具发货通知 (xpay_goods_deliver_notify)
 *
 * <p>微信侧无签名明文推送, 报文字段与通知参数一一对应, 真伪以服务端
 * {@code /xpay/query_order} 反查订单支付状态为准</p>
 *
 * @author noah
 */
@Data
public class XpayDeliverNotifyDTO {

    /**
     * 小程序原始 ID
     */
    @Alias("ToUserName")
    private String toUserName;

    /**
     * 发送方 openid
     *
     * @ext 道具发货场景固定为微信官方 openid
     */
    @Alias("FromUserName")
    private String fromUserName;

    /**
     * 消息发送时间, 秒级时间戳
     */
    @Alias("CreateTime")
    private Long createTime;

    /**
     * 消息类型
     *
     * @ext 固定为 event
     */
    @Alias("MsgType")
    private String msgType;

    /**
     * 事件类型
     *
     * @ext 本业务只处理 xpay_goods_deliver_notify
     */
    @Alias("Event")
    private String event;

    /**
     * 用户 openid
     */
    @Alias("OpenId")
    private String openId;

    /**
     * 业务订单号
     */
    @Alias("OutTradeNo")
    private String outTradeNo;

    /**
     * 环境配置
     *
     * @ext 0 现网(正式), 1 沙箱
     */
    @Alias("Env")
    private Integer env;

    /**
     * 微信支付信息
     */
    @Alias("WeChatPayInfo")
    private WeChatPayInfo weChatPayInfo;

    /**
     * 道具参数信息
     */
    @Alias("GoodsInfo")
    private GoodsInfo goodsInfo;

    /**
     * 微信支付信息
     *
     * @author noah
     */
    @Data
    public static class WeChatPayInfo {

        /**
         * 微信支付商户单号
         */
        @Alias("MchOrderNo")
        private String mchOrderNo;

        /**
         * 交易单号 (微信支付订单号)
         */
        @Alias("TransactionId")
        private String transactionId;

        /**
         * 用户支付时间, 秒级时间戳
         */
        @Alias("PaidTime")
        private Long paidTime;
    }

    /**
     * 道具参数信息
     *
     * @author noah
     */
    @Data
    public static class GoodsInfo {

        /**
         * 道具 ID
         */
        @Alias("ProductId")
        private String productId;

        /**
         * 数量
         */
        @Alias("Quantity")
        private Integer quantity;

        /**
         * 物品原始价格, 单位分
         */
        @Alias("OrigPrice")
        private Long origPrice;

        /**
         * 物品实际支付价格, 单位分
         */
        @Alias("ActualPrice")
        private Long actualPrice;

        /**
         * 透传信息
         */
        @Alias("Attach")
        private String attach;
    }
}
