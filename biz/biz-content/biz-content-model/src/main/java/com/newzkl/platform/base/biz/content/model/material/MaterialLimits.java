package com.newzkl.platform.base.biz.content.model.material;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 素材库限制参数
 *
 * <p>由应用层从平台配置装配后传入领域层, 领域层不依赖配置类</p>
 *
 * @author Reach
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialLimits {

    /**
     * 单账号素材总条数上限
     * @ext 图片与视频合计计数
     */
    private Integer maxCount;

    /**
     * 单张图片大小上限(字节)
     */
    private Long imageMaxBytes;

    /**
     * 单个视频大小上限(字节)
     */
    private Long videoMaxBytes;

    /**
     * 视频时长上限(秒)
     */
    private Integer videoMaxSeconds;

    /**
     * 单次上传图片条数上限
     */
    private Integer imageBatchMax;

    /**
     * 单次上传视频条数上限
     */
    private Integer videoBatchMax;
}