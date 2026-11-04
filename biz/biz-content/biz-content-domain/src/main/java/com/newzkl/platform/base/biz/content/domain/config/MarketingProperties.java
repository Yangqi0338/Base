package com.newzkl.platform.base.biz.content.domain.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 营销日历配置
 *
 * @author KC
 */
@Configuration
@ConfigurationProperties(prefix = "platform.marketing")
public class MarketingProperties {

    /**
     * 查询与同步的时间浮动天数
     * @ext 天, 以今天为中心前后各 N 天
     */
    public static int rangeDays = 30;

    /**
     * 同步任务上游调用间隔
     * @ext 毫秒, 串行拉取时使用
     */
    public static long syncSleepMillis = 300L;

    public void setRangeDays(int rangeDays) {
        MarketingProperties.rangeDays = rangeDays;
    }

    public void setSyncSleepMillis(long syncSleepMillis) {
        MarketingProperties.syncSleepMillis = syncSleepMillis;
    }
}
