package com.newzkl.platform.base.biz.content.action.mq;

import com.newzkl.platform.base.biz.content.domain.video.VideoDomain;
import com.newzkl.platform.base.biz.content.model.event.MaterialEditEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

/**
 * 素材编辑同步渠道视频消费者
 */
@Slf4j
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.MATERIAL_EDIT_VIDEO_MESSAGE, tag = MQ.Tag.MATERIAL_EDIT_EVENT)
public class MaterialEditConsumer extends AbstractMessageMQPushConsumer<MaterialEditEvent> {

    private final VideoDomain videoDomain;

    @Override
    public void remoteProcess(MaterialEditEvent message, Map<String, Object> extMap) {
        if (message == null || message.getMaterialId() == null) {
            log.warn("[content][material-edit] 素材编辑事件缺少素材主键, 跳过");
            return;
        }
        videoDomain.syncMaterialDisplay(message.getMaterialId());
    }
}
