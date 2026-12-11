package com.newzkl.platform.base.biz.sys.action.mq;

import com.newzkl.platform.base.biz.sys.domain.service.FolderDomain;
import com.newzkl.platform.base.biz.sys.model.folder.event.FolderCountEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQConsumer;
import com.newzkl.platform.base.common.core.mq.infrastructure.consumer.AbstractMessageMQPushConsumer;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.RequiredArgsConstructor;

import java.util.Map;

/**
 * 文件夹条目数量消费者
 *
 * <p>幂等由本地消息基类保证, 同一消息只应用一次增量</p>
 *
 * @author KC
 */
@RequiredArgsConstructor
@MQConsumer(consumerGroup = MQ.Tag.FOLDER_COUNT_SYS_MESSAGE, tag = MQ.Tag.FOLDER_COUNT_EVENT)
public class FolderCountConsumer extends AbstractMessageMQPushConsumer<FolderCountEvent> {

    private final FolderDomain folderDomain;

    @Override
    public void remoteProcess(FolderCountEvent message, Map<String, Object> extMap) {
        folderDomain.applyCount(message);
    }
}
