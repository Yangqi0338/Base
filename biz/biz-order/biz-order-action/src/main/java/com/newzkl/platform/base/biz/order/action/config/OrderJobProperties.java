package com.newzkl.platform.base.biz.order.action.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 订单 Job 配置属性
 *
 * <p>前缀 {@code platform.order}, 未在外部配置时取本类默认值。Nacos 改后随
 * {@code spring.config.import ... refresh=true} 重新绑定, 无需重启。</p>
 *
 * @author KC
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "platform.order")
public class OrderJobProperties {

    /**
     * 测试物流前缀
     *
     * <p>非 prod 环境下, 物流单号以该前缀开头的订单跳过超时等待, 直接收货并完成,
     * 供测试环境加快订单流转以验证结算。留空即不生效; prod 环境下即使配置也不生效
     * ({@code SecurityContextHolder.isProd()} 双保险)。真实快递单号不要以该前缀开头。</p>
     */
    private String testExpressPrefix;
}
