package com.newzkl.platform.base.biz.order.domain.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 结算配置属性
 *
 * <p>前缀 {@code platform.settle}, 未在外部配置时取本类默认值。Nacos 改后随
 * {@code spring.config.import ... refresh=true} 重新绑定, 无需重启。</p>
 *
 * @author KC
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "platform.settle")
public class SettleCycleProperties {

    /**
     * 账期覆盖天数 (测试环境把结算周期调小用)
     *
     * <p>&gt; 0 时忽略供应商账期配置, 结算日 = 到期日 + (本值 - 1) 天 —— 值=1 即到期当天结算;
     * 未配置或 &lt;= 0 时按账期推算, 生产留空即恢复真实账期。</p>
     */
    private Integer overridePeriodDays;
}
