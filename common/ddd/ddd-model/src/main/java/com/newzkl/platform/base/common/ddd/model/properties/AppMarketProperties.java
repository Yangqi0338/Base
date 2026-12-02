package com.newzkl.platform.base.common.ddd.model.properties;

import lombok.Getter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 应用市场配置属性
 *
 * <p>Nacos 配置 {@code platform.appmarket.config-phase} 控制业务读取一期还是二期配置,
 * 缺省一期以保持现网行为</p>
 *
 * @author noah
 */
@Configuration
@ConfigurationProperties(prefix = "platform.appmarket")
public class AppMarketProperties {

    /**
     * 配置阶段
     */
    public static ConfigPhase configPhase = ConfigPhase.PHASE_1;

    /**
     * 设置配置阶段
     *
     * @param configPhase 配置阶段
     */
    public void setConfigPhase(ConfigPhase configPhase) {
        AppMarketProperties.configPhase = configPhase;
    }

    /**
     * 是否二期
     *
     * @return true=二期, false=一期或未配置
     */
    public static boolean isPhase2() {
        return ConfigPhase.PHASE_2 == configPhase;
    }

    /**
     * 配置阶段
     */
    @Getter
    public enum ConfigPhase {
        /** 一期 */
        PHASE_1,
        /** 二期 */
        PHASE_2,
        ;
    }
}
