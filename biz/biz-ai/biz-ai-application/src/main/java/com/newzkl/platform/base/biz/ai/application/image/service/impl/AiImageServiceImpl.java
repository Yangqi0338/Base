package com.newzkl.platform.base.biz.ai.application.image.service.impl;

import com.newzkl.platform.base.biz.ai.application.image.service.AiImageService;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageBackgroundSpec;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSceneGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitSpec;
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
 * <p>应用层只做场景参数适配与用例编排, 定价解析、计费规则与落表下沉 {@link AiImageDomain}</p>
 */
@Service
@RequiredArgsConstructor
public class AiImageServiceImpl implements AiImageService {

    private final AiImageDomain aiImageDomain;
    private final AiProperties aiProperties;

    @Override
    public AiImageWalletRes wallet(Long accountId) {
        return aiImageDomain.wallet(accountId);
    }

    @Override
    public List<AiModelConfigRes> modelList() {
        return aiImageDomain.availableModels();
    }

    @Override
    public AiImageGenerateRes generateScene(Long accountId, AiImageSceneGenerateReq req) {
        AiImageDrawRequest drawRequest = new AiImageDrawRequest(req.getModelId(), AiEnum.ImageScene.SCENE,
                req.getImageUrls(), req.getItemDescription(), req.getCount(), null, null,
                req.getRatio(), req.getResolution(), req.getIdempotentKey());
        return aiImageDomain.create(accountId, drawRequest);
    }

    @Override
    public AiImageGenerateRes generateWhiteBackground(Long accountId, AiImageWhiteBackgroundGenerateReq req) {
        // 商品类目暂不由前端指定, 服务端固定取 OTHER
        AiImageBackgroundSpec background = new AiImageBackgroundSpec(AiEnum.ImageClassify.OTHER, req.getPrompt());
        AiImageDrawRequest drawRequest = new AiImageDrawRequest(req.getModelId(), AiEnum.ImageScene.WHITE_BG,
                List.of(req.getImageUrl()), null, req.getCount(), null, background, null, null,
                req.getIdempotentKey());
        return aiImageDomain.create(accountId, drawRequest);
    }

    @Override
    public AiImageGenerateRes generateSuit(Long accountId, AiImageSuitGenerateReq req) {
        // 商品类目暂不由前端指定, 服务端固定取 OTHER
        AiImageSuitSpec suit = new AiImageSuitSpec(AiEnum.ImageClassify.OTHER, req.getTaskQuality(),
                req.getCoverCount(), req.getDetailCount());
        AiImageDrawRequest drawRequest = new AiImageDrawRequest(req.getModelId(), AiEnum.ImageScene.SUIT, req.getImageUrls(),
                req.getProductFeatures(), null, suit, null, req.getRatio(), null, req.getIdempotentKey());
        return aiImageDomain.create(accountId, drawRequest);
    }

    @Override
    public int pollUnfinished(int limit) {
        return aiImageDomain.pollUnfinished(limit, aiProperties.getImageTimeoutSeconds());
    }
}