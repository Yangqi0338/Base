package com.newzkl.platform.base.biz.content.domain.adapt.api;

import com.newzkl.platform.base.biz.content.model.event.MaterialCreatedEvent;
import com.newzkl.platform.base.biz.content.model.event.MaterialRelationCreatedEvent;
import com.newzkl.platform.base.biz.content.model.event.VideoReferenceCreatedEvent;

/**
 * 素材业务事件出站端口
 */
public interface MessageApi {

    /**
     * 发布素材展示信息编辑事件
     *
     * @param materialId 素材主键
     */
    void publishEdit(Long materialId);

    /**
     * 发布业务素材新增事件
     *
     * @param event 事件负载
     */
    void publishCreated(MaterialCreatedEvent event);

    /**
     * 发布一次业务动作新增的全部素材业务关系
     *
     * @param event 事件负载
     */
    void publishRelationsCreated(MaterialRelationCreatedEvent event);

    /**
     * 发布渠道视频引用新增事件
     *
     * @param event 事件负载
     */
    void publishVideoReferenceCreated(VideoReferenceCreatedEvent event);
}
