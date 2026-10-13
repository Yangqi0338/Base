package com.newzkl.platform.base.biz.ai.application.image.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.application.image.service.AiImageService;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageDomain;
import com.newzkl.platform.base.biz.ai.model.image.AiImageBackgroundSpec;
import com.newzkl.platform.base.biz.ai.model.image.AiImageClassify;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageScene;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSceneGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitSpec;
import com.newzkl.platform.base.biz.ai.model.image.AiImageTaskRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWalletRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWhiteBackgroundGenerateReq;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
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
    public AiImageGenerateRes generateScene(Long accountId, AiImageSceneGenerateReq req) {
        AiImageDrawRequest drawRequest = new AiImageDrawRequest(req.getModelId(), AiImageScene.SCENE,
                req.getImageUrls(), req.getItemDescription(), req.getCount(), null, null,
                req.getRatio(), req.getResolution(), req.getIdempotentKey());
        return aiImageDomain.create(accountId, drawRequest);
    }

    @Override
    public AiImageGenerateRes generateWhiteBackground(Long accountId, AiImageWhiteBackgroundGenerateReq req) {
        // 商品类目暂不由前端指定, 服务端固定取 OTHER
        AiImageBackgroundSpec background = new AiImageBackgroundSpec(AiImageClassify.OTHER, req.getPrompt());
        AiImageDrawRequest drawRequest = new AiImageDrawRequest(req.getModelId(), AiImageScene.WHITE_BG,
                List.of(req.getImageUrl()), null, req.getCount(), null, background, null, null,
                req.getIdempotentKey());
        return aiImageDomain.create(accountId, drawRequest);
    }

    @Override
    public AiImageGenerateRes generateSuit(Long accountId, AiImageSuitGenerateReq req) {
        AiImageSuitSpec suit = new AiImageSuitSpec(req.getImageContentType(), req.getTaskQuality());
        AiImageDrawRequest drawRequest = new AiImageDrawRequest(req.getModelId(), AiImageScene.SUIT, req.getImageUrls(),
                req.getProductFeatures(), req.getCount(), suit, null, req.getRatio(), null, req.getIdempotentKey());
        return aiImageDomain.create(accountId, drawRequest);
    }

    @Override
    public AiImageTaskRes result(Long accountId, String taskNo) {
        return aiImageDomain.queryResult(accountId, taskNo);
    }

    @Override
    public int pollUnfinished(int limit) {
        return aiImageDomain.pollUnfinished(limit, aiProperties.getImageTimeoutSeconds());
    }

    @Override
    public Page<AiImageTaskRes> page(Long accountId, AiTaskQuery query) {
        return aiImageDomain.page(accountId, query);
    }
}