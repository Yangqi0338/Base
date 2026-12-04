package com.newzkl.platform.base.common.ddd.model.properties;

import cn.hutool.core.lang.Opt;
import cn.hutool.core.map.MapUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

/**
 * 财务域配置根
 *
 * <p>密钥类配置一律不落代码默认值, 由外部配置注入:</p>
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

    /**
     * 微信小程序虚拟支付配置
     *
     * <p>小程序内商户余额充值走微信虚拟支付(道具直购 short_series_goods), 档位与微信后台
     * 配置的虚拟商品一一对应, 充值金额只信本配置, 不信前端传值</p>
     *
     * <p>静态字段 + 实例 setter 模式: Spring 绑定走实例 setter, 业务侧静态引用免注入;
     * 凭证类字段(offerId/appKey/token/aesKey)不落代码默认值, 由外部配置(Nacos scm.yml)注入</p>
     *
     * @author noah
     */
    @Configuration
    @ConfigurationProperties(prefix = "platform.fi.xpay")
    public static class XpayProperties {

        /**
         * 是否启用虚拟支付充值
         *
         * <p>未启用时充值下单与档位查询直接拒绝</p>
         */
        public static boolean enabled = false;
        /**
         * 虚拟支付商户号 offerId
         *
         * <p>微信小程序后台开通虚拟支付后获取</p>
         */
        public static String offerId;
        /**
         * 正式环境 AppKey
         */
        public static String appKey;
        /**
         * 沙箱环境 AppKey
         */
        public static String sandboxAppKey;
        /**
         * 消息推送 Token
         *
         * <p>微信后台消息推送配置, 用于发货通知回调验签(echostr/URL 验证)</p>
         */
        public static String token;
        /**
         * 消息推送 AESKey
         *
         * <p>微信后台消息推送配置, 用于发货通知回调报文解密</p>
         */
        public static String aesKey;
        /**
         * 充值档位列表
         */
        public static List<GoodsItem> goods = new ArrayList<>();
        /**
         * 支付环境
         *
         * @ext 0 现网(正式), 1 沙箱; env=1 时签名用 sandboxAppKey
         */
        public static Integer env = 0;

        public void setEnv(Integer env) {
            XpayProperties.env = env;
        }

        public void setEnabled(boolean enabled) {
            XpayProperties.enabled = enabled;
        }

        public void setOfferId(String offerId) {
            XpayProperties.offerId = offerId;
        }

        public void setAppKey(String appKey) {
            XpayProperties.appKey = appKey;
        }

        public void setSandboxAppKey(String sandboxAppKey) {
            XpayProperties.sandboxAppKey = sandboxAppKey;
        }

        public void setToken(String token) {
            XpayProperties.token = token;
        }

        public void setAesKey(String aesKey) {
            XpayProperties.aesKey = aesKey;
        }

        public void setGoods(List<GoodsItem> goods) {
            XpayProperties.goods = goods == null ? new ArrayList<>() : goods;
        }

        /**
         * 按虚拟商品 ID 查充值档位
         *
         * @param goodsId 虚拟商品 ID, 与微信后台配置一致
         * @return 命中的档位, 查无返回 null
         */
        public static GoodsItem goods(String goodsId) {
            return goods.stream()
                    .filter(item -> Objects.equals(item.getGoodsId(), goodsId))
                    .findFirst()
                    .orElse(null);
        }

        /**
         * 充值档位项
         *
         * @author noah
         */
        @Data
        public static class GoodsItem {

            /**
             * 虚拟商品 ID
             *
             * @ext 与微信后台虚拟支付商品配置一致, 前端按此 ID 选档
             */
            private String goodsId;
            /**
             * 档位名称
             *
             * @ext 展示用, 如 "100元充值包"
             */
            private String name;
            /**
             * 面额, 单位分
             *
             * @ext 须与微信后台该商品配置价一致, 下单/核销均以此为准
             */
            private Long amountFen;
        }
    }

    @AllArgsConstructor
    @Getter
    public static enum HuiFuNotifyEnum { bindCard,pay,refund,withdraw; }

}
