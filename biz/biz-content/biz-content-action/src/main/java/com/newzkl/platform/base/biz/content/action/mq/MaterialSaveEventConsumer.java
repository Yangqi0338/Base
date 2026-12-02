package com.newzkl.platform.base.biz.content.action.mq;

import com.newzkl.platform.base.biz.content.domain.adapt.api.FolderApi;
import com.newzkl.platform.base.biz.content.model.event.MaterialCreatedEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.RequiredArgsConstructor;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * 素材创建事件消费者，触发文件夹计数更新
 *
 * <p>监听 material:save 事件，当普通素材（带 folderId）新增时，调用 FolderFacade 发送文件夹计数增量</p>
 *
 * @author KC
 */
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.MATERIAL_SAVE_SYS_MESSAGE, tag = MQ.Tag.MATERIAL_SAVE_EVENT)
public class MaterialSaveEventConsumer extends AbstractMessageMQPushConsumer<MaterialCreatedEvent> {

    private final FolderApi folderApi;

    @Override
    public void remoteProcess(MaterialCreatedEvent message, Map<String, Object> extMap) {
        if (message == null || message.getSupplierId() == null || message.getFolderId() == null) {
            return;
        }
        folderApi.publishCount(message.getSupplierId(),
                Collections.singletonMap(message.getFolderId(), 1));
    }
}
