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

    /**
     * 单日热点返回条数
     * @ext 默认 10, 小于等于 0 不限制
     */
    public static int dayDetailLimit = 10;

    /**
     * 趋势返回天数
     * @ext 默认 21, 以节点日期为中心取窗口; 小于等于 0 不限制
     */
    public static int trendDays = 21;

    public void setRangeDays(int rangeDays) {
        MarketingProperties.rangeDays = rangeDays;
    }

    public void setSyncSleepMillis(long syncSleepMillis) {
        MarketingProperties.syncSleepMillis = syncSleepMillis;
    }

    public void setDayDetailLimit(int dayDetailLimit) {
        MarketingProperties.dayDetailLimit = dayDetailLimit;
    }

    public void setTrendDays(int trendDays) {
        MarketingProperties.trendDays = trendDays;
    }
}
