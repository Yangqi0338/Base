package com.newzkl.platform.base.common.ddd.model.properties;

import cn.hutool.core.lang.Opt;
import cn.hutool.core.map.MapUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * 财务域配置根
 *
 * <p>密钥类配置一律不落代码默认值, 由 Nacos {@code platform-share-config.yml} 注入:</p>
 * <pre>
 * scm:
 *   fi:
 *     huifu:
 *       public-key: ${HUIFU_PUBLIC_KEY}
 *       private-key: ${HUIFU_PRIVATE_KEY}
 * </pre>
 *
 * @author KC
 */
@Configuration
@ConfigurationProperties(prefix = "platform.fi")
public class FinanceProperties {

    /**
     * 单笔充值最低金额
     *
     * <p><b>已不再用于充值校验</b>: 94 裁决后充值上下限改读字典 {@code DictEnum.Key.ORDER_CONFIG}
     * 的 {@code rechargeMinAmount}/{@code rechargeMaxAmount} (见
     * {@code OrderConfigVO#rechargeMinAmountOrDefault()}), 本字段仅保留配置兼容, 新代码勿再引用。</p>
     *
     * @ext 单位元, 含边界; 历史默认 1 元
     * @deprecated 改用字典 ORDER_CONFIG 的 rechargeMinAmount
     */
    @Deprecated
    public static BigDecimal rechargeMinAmount = new BigDecimal("1");
    /**
     * 单笔充值最高金额
     *
     * <p><b>已不再用于充值校验</b>: 改读字典 {@code ORDER_CONFIG} 的 {@code rechargeMaxAmount}。</p>
     *
     * @ext 单位元, 含边界; 历史默认 100000 元
     * @deprecated 改用字典 ORDER_CONFIG 的 rechargeMaxAmount
     */
    @Deprecated
    public static BigDecimal rechargeMaxAmount = new BigDecimal("100000");

    /**
     * @deprecated 充值上下限改读字典 ORDER_CONFIG, 该 setter 仅为历史配置绑定兼容保留
     */
    @Deprecated
    public void setRechargeMinAmount(BigDecimal rechargeMinAmount) {
        FinanceProperties.rechargeMinAmount = rechargeMinAmount;
    }

    /**
     * @deprecated 充值上下限改读字典 ORDER_CONFIG, 该 setter 仅为历史配置绑定兼容保留
     */
    @Deprecated
    public void setRechargeMaxAmount(BigDecimal rechargeMaxAmount) {
        FinanceProperties.rechargeMaxAmount = rechargeMaxAmount;
    }

    /**
     * 汇付支付配置
     *
     * <p>静态字段 + 实例 setter 模式: Spring 绑定走实例 setter, 业务侧静态引用免注入。</p>
     *
     * @author KC
     */
    @Configuration
    @ConfigurationProperties(prefix = "platform.fi.huifu")
    @Getter
    public static class HuiFuProperties {
        /* ============= 通知Notify ============= */
        // 绑卡通知
        private static final Map<HuiFuNotifyEnum, String> notifyUri = new HashMap<>();
        /**
         * 汇付平台RSA公钥
         */
        public static String publicKey;
        /**
         * 商户RSA私钥
         */
        public static String privateKey;
        public static String productId;
        public static String sysId;
        public static String id;
        public static String baseUrl;
        /* ============= 业务参数 ============= */
        // 结算周期
        public static String settleCycle = "T1";
        // 测试环境价格装饰模式
        public static Integer devDecorateMode = 0;
        public static String wxAppId;
        public static String wxAppSecret;
        private static String notifyPreUrl;

        public void setPublicKey(String publicKey) {
            HuiFuProperties.publicKey = publicKey;
        }

        public void setPrivateKey(String privateKey) {
            HuiFuProperties.privateKey = privateKey;
        }

        public void setBaseUrl(String baseUrl) {
            HuiFuProperties.baseUrl = baseUrl;
        }

        public void setNotifyPreUrl(String notifyPreUrl) {
            HuiFuProperties.notifyPreUrl = notifyPreUrl;
        }

        public void setNotifyUri(Map<String, String> notifyUri) {
            notifyUri.forEach((key, value) -> HuiFuProperties.notifyUri.put(HuiFuNotifyEnum.valueOf(key), value));
        }

        public static String getUrl(HuiFuNotifyEnum notifyEnum){
            String uri = notifyUri.get(notifyEnum);
            if (uri == null){
                return null;
            }
            return notifyPreUrl + uri;
        }

        public static String getHuiFuId(){
            return Opt.ofNullable(id).orElse(sysId);
        }

        public void setProductId(String productId) {
            HuiFuProperties.productId = productId;
        }

        public void setSysId(String sysId) {
            HuiFuProperties.sysId = sysId;
        }

        public void setId(String id) {
            HuiFuProperties.id = id;
        }

        public void setSettleCycle(String settleCycle) {
            HuiFuProperties.settleCycle = settleCycle;
        }

        public void setDevDecorateMode(Integer devDecorateMode) {
            HuiFuProperties.devDecorateMode = devDecorateMode;
        }

        public void setWxAppId(String wxAppId) {
            HuiFuProperties.wxAppId = wxAppId;
        }
        public void setWxAppSecret(String wxAppSecret) {
            HuiFuProperties.wxAppSecret = wxAppSecret;
        }
    }

    @AllArgsConstructor
    @Getter
    public static enum HuiFuNotifyEnum { bindCard,pay,refund,withdraw; }

}
