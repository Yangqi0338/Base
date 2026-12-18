package com.newzkl.platform.base.common.ddd.model.enums.sys;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.stream.Stream;

/**
 * @author fang
 */
public class DictEnum {

    @Getter
    @AllArgsConstructor
    public enum Key {
        /** 对公账户配置 */
        PURSE(1001L,"对公账户配置"),
        /** 订单配置 */
        ORDER_CONFIG(1002L, "订单配置"),
        /** 总平台页面名称背景图配置 */
        PAGE_UI_CONFIG(1003L,"总平台页面名称背景图配置"),
        /** 供应商配置 */
        SUPPLIER_CONFIG(1004L, "供应商配置"),
        /** 全局渠道商服务费 */
        CHANNEL_SERVICE_FEE(1005L, "全局渠道商服务费"),
        /** 数智门店设置 */
        CHANNEL_CONFIG(1006L, "数智门店设置"),
        /** 商品配置 */
        GOODS_CONFIG(1007L, "商品配置"),
        /** 讲师分类头像 */
        LECTURER_CATEGORY_HEAD(1009L, "讲师分类头像"),
        /** 讲师头像 */
        LECTURER_HEAD(1010L, "讲师头像"),
        /** 区块链配置 */
        BLOCKCHAIN_CONFIG(1011L, "区块链配置"),
        /** 平台客服信息配置 */
        CUSTOMER_SERVICE_CONFIG(1014L, "平台客服信息配置"),
        /** CCI分销活动配置 */
        CCI_ACTIVITY_CONFIG(1015L, "CCI分销活动配置"),
        /** 裂变配置 */
        FISSION_CONFIG(1016L, "裂变配置"),
        /** CCI入账逻辑配置 */
        CCI_INCOME_CONFIG(1017L, "CCI入账逻辑配置"),
        /** 会员靓号配置 */
        MEMBER_NO_CONFIG(1018L, "会员靓号配置"),
        /** 供应商登录页信息配置 */
        SUPPLIER_LOGIN_INFO(1019L, "供应商登录页信息"),
        ;
        private final Long code;
        private final String value;

        public static Key getByCode(Long code) {
            return Stream.of(Key.values())
                    .filter(extension -> extension.getCode().equals(code))
                    .findFirst()
                    .orElse(null);
        }
    }
}
