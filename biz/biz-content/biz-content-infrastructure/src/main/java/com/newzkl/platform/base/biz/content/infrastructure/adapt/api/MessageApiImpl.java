package com.newzkl.platform.base.biz.content.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.content.model.event.MaterialCreatedEvent;
import com.newzkl.platform.base.biz.content.model.event.MaterialEditEvent;
import com.newzkl.platform.base.biz.content.model.event.MaterialRelationCreatedEvent;
import com.newzkl.platform.base.biz.content.model.event.VideoReferenceCreatedEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 素材业务事件出站适配器
 */
@Slf4j
@Component("messageApi")
public class MessageApiImpl implements MessageApi {

    @Override
    public void publishEdit(Long materialId) {
        MQUtil.send(MQ.Tag.MATERIAL_EDIT_EVENT, new MaterialEditEvent(materialId));
        log.info("素材展示信息编辑事件已投递 tag={} materialId={}", MQ.Tag.MATERIAL_EDIT_EVENT, materialId);
    }

    @Override
    public void publishCreated(MaterialCreatedEvent event) {
        MQUtil.send(MQ.Tag.MATERIAL_CREATE_EVENT, event);
        log.info("业务素材新增事件已投递 tag={} materialId={}", MQ.Tag.MATERIAL_CREATE_EVENT, event.getMaterialId());
    }

    @Override
    public void publishRelationsCreated(MaterialRelationCreatedEvent event) {
        MQUtil.send(MQ.Tag.MATERIAL_RELATION_CREATE_EVENT, event);
        log.info("业务素材关系新增事件已投递 tag={} supplierId={} relationCount={}",
                MQ.Tag.MATERIAL_RELATION_CREATE_EVENT, event.getSupplierId(), event.getRelations().size());
    }

    @Override
    public void publishVideoReferenceCreated(VideoReferenceCreatedEvent event) {
        MQUtil.send(MQ.Tag.VIDEO_REFERENCE_CREATE_EVENT, event);
        log.info("渠道视频引用新增事件已投递 tag={} videoId={} materialId={}",
                MQ.Tag.VIDEO_REFERENCE_CREATE_EVENT, event.getVideoId(), event.getMaterialId());
    }
}
