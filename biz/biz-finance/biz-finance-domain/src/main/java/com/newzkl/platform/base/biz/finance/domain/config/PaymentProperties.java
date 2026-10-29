package com.newzkl.platform.base.biz.finance.domain.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 支付单配置属性
 *
 * <p>前缀 {@code platform.fi.payment}, 未在外部配置时取本类默认值。Nacos 改后随
 * {@code spring.config.import ... refresh=true} 重新绑定, 无需重启。</p>
 *
 * @author KC
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "platform.fi.payment")
public class PaymentProperties {

    /**
     * 支付单取消时长 (分钟)
     *
     * <p>支付单落库时按「创建时间 + 本时长」预写 {@code cancel_time}, 超时关单任务扫描
     * {@code cancel_time <= 当前时刻} 的待支付单并关闭; 支付凭证回放的有效期同以该列为界,
     * 保证「支付单被关闭」与「凭证失效」同一时刻生效。默认 60 分钟。</p>
     *
     * @ext 单位分钟, 须为正整数; 非正数时回退默认 60
     */
    private Long cancelMinutes = 60L;
}
