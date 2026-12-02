package com.newzkl.platform.base.biz.order.domain.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 微信小程序发货信息上报配置
 *
 * <p>前缀 {@code platform.wx.shipping}。小程序类目审核通过、完成交易结算管理确认后再在 Nacos 打开开关,
 * 未开前发货流程不调微信。Nacos 改后随 refresh 重新绑定。</p>
 *
 * @author KC
 */
@Configuration
@ConfigurationProperties(prefix = "platform.wx.shipping")
public class WxShippingProperties {

    /**
     * 上报开关, 默认关闭
     */
    public static boolean enabled = false;

    /**
     * 反查微信支付单时, 以订单支付时间为中心的前后窗口分钟数
     */
    public static int payTimeWindowMinutes = 30;

    public void setEnabled(boolean enabled) {
        WxShippingProperties.enabled = enabled;
    }

    public void setPayTimeWindowMinutes(int payTimeWindowMinutes) {
        WxShippingProperties.payTimeWindowMinutes = payTimeWindowMinutes;
    }
}
