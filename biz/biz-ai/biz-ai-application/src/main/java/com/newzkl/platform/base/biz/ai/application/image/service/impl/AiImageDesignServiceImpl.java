package com.newzkl.platform.base.biz.ai.application.image.service.impl;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.application.image.service.AiImageDesignService;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiModelConfigApi;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDesignGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDesignResult;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.common.core.ai.gateway.AiChatGateway;
import com.newzkl.platform.base.common.core.ai.model.AiChatMessage;
import com.newzkl.platform.base.common.core.ai.model.AiChatRequest;
import com.newzkl.platform.base.common.core.ai.model.AiChatRole;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

/**
 * 图片设计生图用例实现
 *
 * <p>推理文案仅用于展示, 失败或发送失败不阻断生图; 生图任务、扣费、转存与日志由领域承载</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiImageDesignServiceImpl implements AiImageDesignService {

    /**
     * 默认推理提示词
     */
    private static final String DEFAULT_SYSTEM_PROMPT =
            "你是图片设计助手。先用一句简洁中文说明你将如何设计，不要输出图片链接；随后系统会生成图片。";

    private final AiImageDomain aiImageDomain;
    private final AiChatGateway chatGateway;
    private final AiModelConfigApi modelConfigApi;

    @Override
    @DistributedLock(key = "'ai:image:design:' + #accountId", waitTime = 0, leaseTime = 780,
            errorMsg = "当前生成人数较多，请稍后重试")
    public AiImageDesignResult design(Long accountId, AiImageDesignGenerateReq req, Consumer<String> onDelta) {
        streamReasoning(req, onDelta);
        return aiImageDomain.drawDesign(accountId, toDrawRequest(req));
    }

    /**
     * 流式输出推理文案
     *
     * @param req     请求
     * @param onDelta 增量回调
     */
    private void streamReasoning(AiImageDesignGenerateReq req, Consumer<String> onDelta) {
        try {
            String scenePrompt = modelConfigApi.requireImageScene(req.getModelId(),
                    AiEnum.ModelSceneCode.IMAGE_DESIGN.name()).getScenePrompt();
            String systemPrompt = StrUtil.isBlank(scenePrompt) ? DEFAULT_SYSTEM_PROMPT : scenePrompt;
            List<AiChatMessage> messages = List.of(
                    new AiChatMessage(AiChatRole.SYSTEM, systemPrompt),
                    new AiChatMessage(AiChatRole.USER, req.getUserPrompt()));
            chatGateway.stream(AiChatRequest.of(messages))
                    .timeout(Duration.ofSeconds(60))
                    .toStream()
                    .forEach(chunk -> {
                        if (StrUtil.isNotBlank(chunk.content())) {
                            try {
                                onDelta.accept(chunk.content());
                            } catch (Exception ignored) {
                                // 客户端断连只停发, 不阻断后续生图
                            }
                        }
                    });
        } catch (Exception e) {
            log.warn("图片设计推理文案生成失败, 继续生图: {}", e.getMessage());
        }
    }

    /**
     * 请求 → 领域绘制请求
     *
     * @param req 请求
     * @return 绘制请求
     */
    private static AiImageDrawRequest toDrawRequest(AiImageDesignGenerateReq req) {
        return new AiImageDrawRequest(req.getModelId(), AiEnum.ModelSceneCode.IMAGE_DESIGN,
                req.getImageUrls(), req.getUserPrompt(), 1, req.getRatio(),
                null, null, null, req.getIdempotentKey(), req.getSpuId(), null);
    }
}
