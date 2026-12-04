package com.newzkl.platform.base.common.core.wechat;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 微信小程序统一配置
 *
 * <p>前缀 {@code platform.wx}，取代旧 {@code wx.ma.*} 与 {@code platform.fi.huifu.wx-app-id/secret}
 * 两套同值配置。Nacos 改后随 ConfigurationPropertiesRebinder 自动重绑定。</p>
 *
 * <p>写法与 {@code SettleCycleProperties} 保持一致：静态字段 + 非 static setter，
 * 任意 Spring 单例内或静态代码中均可直接读取，无需注入 Bean。</p>
 *
 * @author KC
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "platform.wx")
public class WxProperties {

    // ─── 凭据 ─────────────────────────────────────────────────────────────────

    /**
     * 小程序 AppID
     *
     * @ext 对应配置键 platform.wx.app-id
     */
    public static String appId;

    /**
     * 小程序 AppSecret，只经配置注入，不进代码/日志
     *
     * @ext 对应配置键 platform.wx.secret
     */
    public static String secret;

    // ─── 小程序码行为参数 ─────────────────────────────────────────────────────

    /**
     * 小程序码跳转版本: release / trial / develop
     *
     * @ext 对应配置键 platform.wx.env-version，开发体验期 trial，上线改 release
     */
    public static String envVersion = "trial";

    /**
     * 扫码落地页：只能纯页面路径，禁止带查询串（微信 41030 invalid page）；
     * 邀请参数由网关拼到 path query，落地页 onLoad 直取
     *
     * @ext 对应配置键 platform.wx.page，须与小程序真实页面路径一致
     */
    public static String page = "pages/home/index";

    /**
     * 是否校验 page 已发布
     *
     * @ext 对应配置键 platform.wx.check-path，trial 期 false，上线改 true
     */
    public static boolean checkPath = false;

    /**
     * 码图宽度(px)
     *
     * @ext 对应配置键 platform.wx.width
     */
    public static Integer width = 430;

    // ─── Token 缓存参数 ───────────────────────────────────────────────────────

    /**
     * access_token 缓存提前过期秒数（避免边界失效）
     *
     * @ext 对应配置键 platform.wx.expire-ahead-seconds，默认 300
     */
    public static long expireAheadSeconds = 300L;

    // ─── 协议常量（不可配置）─────────────────────────────────────────────────

    /**
     * getwxacode path 微信侧硬限(含落地页路径)
     */
    public static final int WXACODE_PATH_MAX_LENGTH = 128;

    /**
     * 微信 token 失效错误码
     */
    public static final int ERRCODE_INVALID_TOKEN = 40001;

    /**
     * 支付单已发货
     */
    public static final int ERRCODE_ALREADY_SHIPPED = 10060002;

    /**
     * 微信系统繁忙
     */
    public static final int ERRCODE_SYSTEM_BUSY = -1;

    /**
     * get_order_list 单页条数
     *
     * @ext 对应配置键 platform.wx.order-list-page-size
     */
    public static int orderListPageSize = 100;

    /**
     * 顺丰微信运力 ID（顺丰发货须附收件人联系方式）
     *
     * @ext 对应配置键 platform.wx.sf-delivery-id，微信侧固定值一般无需改
     */
    public static String sfDeliveryId = "SF";

    /**
     * 微信发货信息上报开关，默认关闭
     *
     * <p>小程序类目审核通过、完成交易结算管理确认后再在 Nacos 打开，未开前发货流程不调微信。</p>
     *
     * @ext 对应配置键 platform.wx.shipping-enabled
     */
    public static boolean shippingEnabled = false;

    /**
     * 反查微信支付单时，以订单支付时间为中心的前后窗口分钟数
     *
     * @ext 对应配置键 platform.wx.pay-time-window-minutes
     */
    public static int payTimeWindowMinutes = 30;

    /**
     * 发货上报商品描述兜底文案（关联不到 sku 时用）
     *
     * @ext 对应配置键 platform.wx.default-item-name
     */
    public static String defaultItemName = "商品";

    // ─── Setters（Spring 绑定用，非 static）─────────────────────────────────

    public void setAppId(String appId) {
        WxProperties.appId = appId;
    }

    public void setSecret(String secret) {
        WxProperties.secret = secret;
    }

    public void setEnvVersion(String envVersion) {
        WxProperties.envVersion = envVersion;
    }

    public void setPage(String page) {
        WxProperties.page = page;
    }

    public void setCheckPath(boolean checkPath) {
        WxProperties.checkPath = checkPath;
    }

    public void setWidth(Integer width) {
        WxProperties.width = width;
    }

    public void setExpireAheadSeconds(long expireAheadSeconds) {
        WxProperties.expireAheadSeconds = expireAheadSeconds;
    }

    public void setSfDeliveryId(String sfDeliveryId) {
        WxProperties.sfDeliveryId = sfDeliveryId;
    }

    public void setShippingEnabled(boolean shippingEnabled) {
        WxProperties.shippingEnabled = shippingEnabled;
    }

    public void setPayTimeWindowMinutes(int payTimeWindowMinutes) {
        WxProperties.payTimeWindowMinutes = payTimeWindowMinutes;
    }

    public void setDefaultItemName(String defaultItemName) {
        WxProperties.defaultItemName = defaultItemName;
    }

    public void setOrderListPageSize(int orderListPageSize) {
        WxProperties.orderListPageSize = orderListPageSize;
    }
}
