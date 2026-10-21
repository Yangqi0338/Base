package com.newzkl.platform.base.biz.ai.domain.adapt.api;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoTransferCommand;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoStoredFileDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoWatermarkProgressDTO;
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

    /**
     * 发起水印视频处理
     * @param taskNo 平台任务号
     * @param index 产物序号
     * @return 七牛处理任务号
     */
    String submitWatermark(String taskNo, int index);

    /**
     * 查询水印视频处理结果
     * @param taskNo 平台任务号
     * @param index 产物序号
     * @param persistentId 七牛处理任务号
     * @return 水印视频进度
     */
    AiVideoWatermarkProgressDTO pollWatermark(String taskNo, int index, String persistentId);
}
