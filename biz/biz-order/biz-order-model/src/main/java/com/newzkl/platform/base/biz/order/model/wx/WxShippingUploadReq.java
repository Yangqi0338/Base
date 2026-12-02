package com.newzkl.platform.base.biz.order.model.wx;

import lombok.Data;

import java.util.List;

/**
 * 微信发货信息录入请求(业务视图, gateway 负责转 upload_shipping_info 报文)
 *
 * @author KC
 */
@Data
public class WxShippingUploadReq {

    /**
     * 微信支付单号
     */
    private String transactionId;

    /**
     * 支付者 openid
     */
    private String openid;

    /**
     * 发货模式: 1 统一发货, 2 分拆发货
     */
    private Integer deliveryMode;

    /**
     * 分拆发货是否已全部发完(deliveryMode=2 时必填)
     */
    private Boolean allDelivered;

    /**
     * 物流单列表, 1~15 条
     */
    private List<Package> packages;

    /**
     * 物流单
     */
    @Data
    public static class Package {

        /**
         * 物流单号
         */
        private String trackingNo;

        /**
         * 微信运力 id
         */
        private String expressCompany;

        /**
         * 商品信息, ≤120 字
         */
        private String itemDesc;

        /**
         * 收件人联系方式(掩码, 顺丰必填, 其余为 null)
         */
        private String receiverContact;
    }
}
