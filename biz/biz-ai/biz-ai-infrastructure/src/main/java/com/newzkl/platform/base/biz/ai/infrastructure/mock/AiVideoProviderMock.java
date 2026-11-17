package com.newzkl.platform.base.biz.ai.infrastructure.mock;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiVideoProviderApi;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoProviderResultDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoResultDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoSubmitCommand;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * AI 视频供应商临时联调桩
 *
 * <p>TODO 临时联调代码, 联调完成后删除; 开启 {@code platform.ai.video.mock-enabled=true} 后
 * 替代真实供应商: 提交直接受理, 查询固定返回预置成功产物, 不访问 AI 厂商接口</p>
 */
@Component
@Primary
@ConditionalOnProperty(prefix = "platform.ai.video", name = "mock-enabled", havingValue = "true")
public class AiVideoProviderMock implements AiVideoProviderApi {

    /**
     * 固定供应商任务号
     */
    private static final long MOCK_PROVIDER_TASK_ID = 869733108343237L;

    @Override
    public AiVideoProviderResultDTO submitOnce(AiVideoSubmitCommand command) {
        AiVideoProviderResultDTO result = new AiVideoProviderResultDTO();
        result.setAccepted(true);
        result.setRejected(false);
        result.setProviderTaskId(MOCK_PROVIDER_TASK_ID);
        result.setResults(List.of());
        return result;
    }

    @Override
    public AiVideoProviderResultDTO query(Long providerTaskId) {
        AiVideoProviderResultDTO result = new AiVideoProviderResultDTO();
        result.setProviderTaskId(providerTaskId);
        result.setStatus(AiEnum.VideoDrawStatus.SUCCESS);
        result.setAccepted(true);
        result.setRejected(false);
        result.setResults(List.of(mockResult()));
        return result;
    }

    /**
     * 预置成功产物, 原片与水印地址均已存在, 转存与水印阶段会直接跳过
     *
     * @return 固定产物
     */
    private static AiVideoResultDTO mockResult() {
        AiVideoResultDTO video = new AiVideoResultDTO();
        video.setProviderVideoUrl("http://k2-douyin.oss-cn-zhangjiakou.aliyuncs.com/video/splatoon/starlink_0/"
                + "a106d556d68c10bb0676cfa75d648151.mp4");
        video.setVideoUrl("https://zztp.zzxyg88.com/ai/video/869733108343237/0/video.mp4");
        video.setVideoKey("ai/video/869733108343237/0/video.mp4");
        video.setVideoSizeBytes(13600870L);
        video.setVideoHash("lsWuQNr1kGHYeJdfseFigX4I-LhD");
        video.setWatermarkPersistentId("z2.01z221dmt42xdizfnk00mvfexq000k1s");
        video.setWatermarkAttempts(1);
        video.setWatermarkSubmittedAt(1794474387718L);
        video.setWatermarkedVideoUrl("https://zztp.zzxyg88.com/ai/video/869733108343237/0/watermarked.mp4");
        video.setWatermarkedVideoKey("ai/video/869733108343237/0/watermarked.mp4");
        return video;
    }
}
