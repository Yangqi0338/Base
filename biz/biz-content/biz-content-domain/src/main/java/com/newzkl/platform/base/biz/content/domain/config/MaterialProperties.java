package com.newzkl.platform.base.biz.content.domain.config;

import com.newzkl.platform.base.biz.content.model.entity.MaterialLimits;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 素材库配置属性
 *
 * <p>前缀 {@code platform.material}, 未在外部配置时取本类默认值</p>
 *
 * @author Reach
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "platform.material")
public class MaterialProperties {

    /**
     * 单账号素材总条数上限
     * @ext 图片与视频合计计数
     */
    private Integer maxCount = 500;

    /**
     * 单张图片大小上限(字节)
     */
    private Long imageMaxBytes = 10L * 1024 * 1024;

    /**
     * 单个视频大小上限(字节)
     */
    private Long videoMaxBytes = 50L * 1024 * 1024;

    /**
     * 视频时长上限(秒)
     */
    private Integer videoMaxSeconds = 60;

    /**
     * 单次上传图片条数上限
     */
    private Integer imageBatchMax = 20;

    /**
     * 单次上传视频条数上限
     */
    private Integer videoBatchMax = 5;

    /**
     * 素材转视频时的默认分类ID
     * @ext 商品视频未指定分类时使用
     */
    public static final Long TRANSFER_VIDEO_DEFAULT_CATEGORY_ID = 843878595727621L;

    /**
     * 装配素材限制参数
     *
     * @return 素材限制参数
     */
    public MaterialLimits toLimits() {
        return new MaterialLimits(maxCount, imageMaxBytes, videoMaxBytes, videoMaxSeconds,
                imageBatchMax, videoBatchMax);
    }
}