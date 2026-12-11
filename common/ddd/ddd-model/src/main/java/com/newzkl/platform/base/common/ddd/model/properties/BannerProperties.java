package com.newzkl.platform.base.common.ddd.model.properties;

import com.newzkl.platform.base.common.ddd.model.enums.content.BannerBizType;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * 轮播图配置属性
 *
 * <p>前缀 {@code platform.banner}, 未在外部配置时取本类默认值</p>
 *
 * @author KC
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "platform.banner")
public class BannerProperties {

    /**
     * 各业务类型启用数量上限
     * @ext key 为 {@link BannerBizType} 枚举名, 未配置时取默认上限
     */
    private static Map<String, Integer> maxEnabledCount = new HashMap<>();

    /**
     * 默认启用数量上限
     */
    private static Integer defaultMaxEnabledCount = 5;

    public void setMaxEnableCount(Map<String, Integer> maxEnabledCount){
        BannerProperties.maxEnabledCount = maxEnabledCount;
    }

    public void setDefaultMaxEnabledCount(Integer defaultMaxEnabledCount){
        BannerProperties.defaultMaxEnabledCount = defaultMaxEnabledCount;
    }

    /**
     * 取指定业务类型的启用数量上限
     *
     * @param bizType 业务类型
     * @return 启用数量上限
     */
    public static int maxEnabledCount(BannerBizType bizType) {
        if (bizType == null) {
            return defaultMaxEnabledCount;
        }
        Integer configured = maxEnabledCount.get(bizType.name());
        if (configured == null) {
            configured = maxEnabledCount.entrySet().stream()
                    .filter(entry -> entry.getKey().equalsIgnoreCase(bizType.name()))
                    .map(Map.Entry::getValue)
                    .findFirst()
                    .orElse(defaultMaxEnabledCount);
        }
        return configured;
    }
}
