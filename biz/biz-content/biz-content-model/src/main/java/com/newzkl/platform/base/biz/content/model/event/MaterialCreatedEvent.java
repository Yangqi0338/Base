package com.newzkl.platform.base.biz.content.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 业务素材新增事件
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialCreatedEvent implements Serializable {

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

    /**
     * 文件夹主键（普通素材），可空
     */
    private Long folderId;
}
