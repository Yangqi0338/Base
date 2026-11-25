package com.newzkl.platform.base.biz.ai.infrastructure.mock;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiVideoStorageApi;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoStoredFileDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoTransferCommand;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoWatermarkProgressDTO;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * AI 视频存储端口临时联调桩
 *
 * <p>TODO 临时联调代码, 联调完成后删除; 开启 {@code platform.ai.video.mock-enabled=true} 后
 * 替代真实对象存储: 转存直接返回预置成功产物, 水印提交返回固定处理号, 查询固定返回已完成,
 * 不访问七牛与供应商视频源</p>
 */
@Component
@Primary
@ConditionalOnProperty(prefix = "platform.ai.video", name = "mock-enabled", havingValue = "true")
public class AiVideoStorageApiMock implements AiVideoStorageApi {

    /**
     * 固定水印处理任务号
     */
    private static final String MOCK_PERSISTENT_ID = "z2.01z221dmt42xdizfnk00mvfexq000k1s";

    /**
     * 预置视频大小(字节)
     */
    private static final long MOCK_VIDEO_SIZE_BYTES = 13600870L;

    /**
     * 预置视频校验值
     */
    private static final String MOCK_VIDEO_HASH = "lsWuQNr1kGHYeJdfseFigX4I-LhD";

    /**
     * 预置存储域名
     */
    private static final String MOCK_STORAGE_DOMAIN = "https://zztp.zzxyg88.com/";

    @Override
    public AiVideoStoredFileDTO transfer(AiVideoTransferCommand command) {
        return stored(videoKey(command.getTaskNo(), command.getIndex()));
    }

    @Override
    public String submitWatermark(String taskNo, int index) {
        return MOCK_PERSISTENT_ID;
    }

    @Override
    public AiVideoWatermarkProgressDTO pollWatermark(String taskNo, int index, String persistentId) {
        AiVideoWatermarkProgressDTO progress = new AiVideoWatermarkProgressDTO();
        progress.setComplete(true);
        progress.setFailed(false);
        progress.setFile(stored(watermarkedKey(taskNo, index)));
        return progress;
    }

    /**
     * 按固定对象键组装预置存储结果
     *
     * @param key 对象键
     * @return 预置存储结果
     */
    private static AiVideoStoredFileDTO stored(String key) {
        AiVideoStoredFileDTO file = new AiVideoStoredFileDTO();
        file.setKey(key);
        file.setUrl(MOCK_STORAGE_DOMAIN + key);
        file.setSizeBytes(MOCK_VIDEO_SIZE_BYTES);
        file.setHash(MOCK_VIDEO_HASH);
        return file;
    }

    /**
     * 原片对象键
     *
     * @param taskNo 平台任务号
     * @param index 产物序号
     * @return 原片对象键
     */
    private static String videoKey(String taskNo, int index) {
        return "ai/video/" + taskNo + "/" + index + "/video.mp4";
    }

    /**
     * 水印对象键
     *
     * @param taskNo 平台任务号
     * @param index 产物序号
     * @return 水印对象键
     */
    private static String watermarkedKey(String taskNo, int index) {
        return "ai/video/" + taskNo + "/" + index + "/watermarked.mp4";
    }
}
