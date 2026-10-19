package com.newzkl.platform.base.biz.ai.application.image.service.impl;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.ai.application.image.service.AiImageService;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageBackgroundSpec;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDetailPageGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageMainImageGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSceneGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWalletRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWhiteBackgroundGenerateReq;
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.common.core.ai.config.AiProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * AI 做图用例实现
 *
 * <p>应用层只做入参到统一绘制请求的翻译与登录态传递, 计费、风控与任务状态推进都在领域内</p>
 */
@Service
@RequiredArgsConstructor
public class AiImageServiceImpl implements AiImageService {

    private final AiImageDomain aiImageDomain;
    private final AiProperties aiProperties;

    @Override
    public List<AiModelConfigRes> modelList() {
        return aiImageDomain.availableModels();
    }

    @Override
    public AiImageWalletRes wallet(Long accountId) {
        return aiImageDomain.wallet(accountId);
    }

    @Override
    public AiImageGenerateRes generateScene(Long accountId, AiImageSceneGenerateReq req) {
        AiImageDrawRequest request = new AiImageDrawRequest(req.getModelId(), AiEnum.ImageScene.SCENE,
                req.getImageUrls(), req.getUserPrompt(), req.getLen(), req.getWidth(), req.getHeight(),
                null, req.getPeople(), null, null, req.getIdempotentKey());
        return aiImageDomain.create(accountId, request);
    }

    @Override
    public AiImageGenerateRes generateWhiteBackground(Long accountId, AiImageWhiteBackgroundGenerateReq req) {
        AiImageDrawRequest request = new AiImageDrawRequest(req.getModelId(), AiEnum.ImageScene.WHITE_BG,
                List.of(req.getImageUrl()), null, 1, req.getWidth(), req.getHeight(),
                null, null, null, new AiImageBackgroundSpec(req.getPrompt()), req.getIdempotentKey());
        return aiImageDomain.create(accountId, request);
    }

    @Override
    public AiImageGenerateRes generateMainImage(Long accountId, AiImageMainImageGenerateReq req) {
        AiImageDrawRequest request = new AiImageDrawRequest(req.getModelId(), AiEnum.ImageScene.MAIN_IMAGE_SET,
                req.getImages(), null, 5, null, null,
                req.getFormatMode(), null, req.getUserInput(), null, req.getIdempotentKey());
        return aiImageDomain.create(accountId, request);
    }

    @Override
    public AiImageGenerateRes generateDetailPage(Long accountId, AiImageDetailPageGenerateReq req) {
        AiImageDrawRequest request = new AiImageDrawRequest(req.getModelId(), AiEnum.ImageScene.DETAIL_PAGE_SET,
                List.of(req.getImageUrl()), req.getPrompt(), 5, null, null,
                null, null, null, null, req.getIdempotentKey());
        return aiImageDomain.create(accountId, request);
    }

    @Override
    public int pollUnfinished(int limit) {
        return aiImageDomain.pollUnfinished(limit, aiProperties.getImageTimeoutSeconds());
    }
}
