package com.newzkl.platform.base.biz.order.domain.config;

import com.newzkl.platform.base.common.ddd.model.properties.AuthProperties;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 结算配置属性
 *
 * <p>前缀 {@code platform.settle}, 未在外部配置时取本类默认值。Nacos 改后随
 * {@code spring.config.import ... refresh=true} 重新绑定, 无需重启。</p>
 *
 * @author KC
 */
@Slf4j
@Data
@Configuration
@ConfigurationProperties(prefix = "platform.settle")
public class SettleCycleProperties {

    /**
     * 覆盖时长格式: 正整数 + 可选单位 (h 小时 / m 分钟 / d 天), 省略单位按天
     */
    private static final Pattern PERIOD_PATTERN = Pattern.compile("^(\\d+)\\s*([hmdHMD]?)$");

    /**
     * 账期覆盖时长 (测试环境把结算周期调小用)
     *
     * <p>格式为「数字 + 单位」, 单位只认 {@code h} 小时 / {@code m} 分钟 / {@code d} 天, 省略单位按天,
     * 如 {@code 30m}、{@code 2h}、{@code 1d}。配置后忽略供应商账期:
     * 计划结算时刻 = 到期时刻 + 本时长, 故小时/分钟级配置能在当天验证结算时刻推算。
     * 未配置、留空、0 或格式非法时走真实账期推算 —— 生产留空即恢复。</p>
     */
    public static String overridePeriod;

    public void setOverridePeriod(String overridePeriod) {
        SettleCycleProperties.overridePeriod = overridePeriod;
    }

    /**
     * 解析覆盖时长
     *
     * <p>脏配置不得中断结算, 一律告警并回退 null (走真实账期)。</p>
     *
     * @return 覆盖时长; 未配置 / 为 0 / 非法时 null
     */
    public static Duration overrideDuration() {
        if (overridePeriod == null || overridePeriod.isBlank()) {
            return null;
        }
        Matcher matcher = PERIOD_PATTERN.matcher(overridePeriod.trim());
        if (!matcher.matches()) {
            log.warn("结算账期覆盖配置非法, 走真实账期: platform.settle.override-period={}", overridePeriod);
            return null;
        }
        long amount = Long.parseLong(matcher.group(1));
        if (amount <= 0) {
            return null;
        }
        return switch (matcher.group(2).toLowerCase()) {
            case "h" -> Duration.ofHours(amount);
            case "m" -> Duration.ofMinutes(amount);
            default -> Duration.ofDays(amount);
        };
    }
}
