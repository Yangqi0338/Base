package com.newzkl.platform.base.biz.store.model.req;

import com.newzkl.platform.base.common.ddd.model.auth.OauthUserId;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 门店订单支付入参
 *
 * @author KC
 */
@Data
public class StoreOrderPayReq implements Serializable {

    /**
     * 支付方式
     */
    private PaymentEnum.PayType payType;

    /**
     * 下单账号ID
     */
    @OauthUserId
    private Long accountId;

    /**
     * 门店信息
     */
    private StoreInfo storeInfo;

    /**
     * 门店信息
     */
    @Data
    public static class StoreInfo implements Serializable {

        /**
         * 门店名称
         */
        private String storeName;

        /**
         * 门店分类
         */
        private Long storeType;

        /**
         * 门店地址
         */
        private String address;

        /**
         * 负责人
         */
        private String contactName;

        /**
         * 联系方式
         */
        private String contactPhone;
    }
}
