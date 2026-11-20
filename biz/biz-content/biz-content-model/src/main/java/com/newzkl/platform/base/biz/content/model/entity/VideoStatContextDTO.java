package com.newzkl.platform.base.biz.content.model.entity;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 视频统计上下文
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class VideoStatContextDTO extends BaseDTO {

    /**
     * 视频主键
     */
    private Long videoId;

    /**
     * 素材主键
     */
    private Long materialId;

    /**
     * SPU 主键
     */
    private Long spuId;

    /**
     * 供应商账号
     */
    private Long supplierId;

    /**
     * 服务端视频时长(毫秒)
     */
    private Integer durationMs;
}
