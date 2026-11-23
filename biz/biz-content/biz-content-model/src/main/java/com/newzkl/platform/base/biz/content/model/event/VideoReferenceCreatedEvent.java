package com.newzkl.platform.base.biz.content.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 渠道视频引用新增事件
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VideoReferenceCreatedEvent implements Serializable {

    /**
     * 视频主键
     */
    private Long videoId;

    /**
     * 素材主键
     */
    private Long materialId;

    /**
     * 供应商账号主键
     */
    private Long supplierId;

    /**
     * 业务发生时间
     */
    private LocalDateTime occurredAt;
}
