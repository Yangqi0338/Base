package com.newzkl.platform.base.biz.content.model.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 业务素材关系新增事件
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialRelationCreatedEvent implements Serializable {

    /**
     * 供应商账号主键
     */
    private Long supplierId;

    /**
     * 业务发生时间
     */
    private LocalDateTime occurredAt;

    /**
     * 本次真实新增的素材业务关系
     */
    private List<Item> relations;

    /**
     * 素材业务关系
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Item implements Serializable {

        /**
         * 素材主键
         */
        private Long materialId;

        /**
         * 关联业务对象主键
         */
        private Long bizId;
    }
}
