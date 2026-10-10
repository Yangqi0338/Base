package com.newzkl.platform.base.biz.ai.domain.adapt.api;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoTransferCommand;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoStoredFileDTO;
/**
 * 视频产物存储端口
 */
public interface AiVideoStorageApi {
    /**
     * 转存一个视频产物
     * @param command 任务和产物信息
     * @return 我方存储信息
     */
    AiVideoStoredFileDTO transfer(AiVideoTransferCommand command);
}
