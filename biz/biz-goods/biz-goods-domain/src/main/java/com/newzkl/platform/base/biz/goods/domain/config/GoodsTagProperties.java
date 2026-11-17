package com.newzkl.platform.base.biz.goods.domain.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 商品标签配置属性
 *
 * <p>前缀 {@code platform.goods.tag}, 未在外部配置时取本类默认值</p>
 */
@Configuration
@ConfigurationProperties(prefix = "platform.goods.tag")
public class GoodsTagProperties {
    /**
     * 新品周期(自然日)
     * @ext 首次上架当日计为第 1 个自然日, 第 31 个自然日自动取消
     */
    public static Integer newProductDays = 30;

    public void setNewProductDays(Integer newProductDays) {
        if (newProductDays != null) {
            GoodsTagProperties.newProductDays = newProductDays;
        }
    }
}
