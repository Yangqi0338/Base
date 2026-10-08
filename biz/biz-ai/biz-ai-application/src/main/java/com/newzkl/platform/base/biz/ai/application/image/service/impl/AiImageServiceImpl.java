package com.newzkl.platform.base.biz.ai.application.image.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.application.image.service.AiImageService;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageDomain;
import com.newzkl.platform.base.biz.ai.domain.pricing.AiMediaPriceDomain;
import com.newzkl.platform.base.biz.ai.model.image.AiImageBackgroundSpec;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImagePricing;
import com.newzkl.platform.base.biz.ai.model.image.AiImageScene;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSceneGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitSpec;
import com.newzkl.platform.base.biz.ai.model.image.AiImageTaskRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageUnitPrice;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWalletRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWhiteBackgroundGenerateReq;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceCode;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.common.core.ai.config.AiProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * AI 做图用例实现
 *
 * <p>应用层只负责定价(读配置)与用例编排, 计费规则与落表下沉 {@link AiImageDomain}</p>
 */
@Service
@RequiredArgsConstructor
public class AiImageServiceImpl implements AiImageService {

    private final AiImageDomain aiImageDomain;
    private final AiProperties aiProperties;
    private final AiMediaPriceDomain priceDomain;

    @Override
    public AiImageWalletRes wallet(Long accountId) {
        AiImagePricing pricing = pricing(AiImageScene.SCENE);
        return new AiImageWalletRes(aiImageDomain.marketingBalance(accountId),
                pricing.scene().revenue(), pricing.suit().revenue(), pricing.aplus().revenue(),
                priceDomain.requireConfigured(AiMediaPriceCode.WHITE_BG).getUnitPrice());
    }

    @Override
    public AiImageGenerateRes generateScene(Long accountId, AiImageSceneGenerateReq req) {
        return generateSingleScene(accountId, req, AiImageScene.SCENE);
    }

    @Override
    public AiImageGenerateRes generateWhiteBackground(Long accountId, AiImageWhiteBackgroundGenerateReq req) {
        AiImageBackgroundSpec background = new AiImageBackgroundSpec(req.getClassifyId(), req.getPrompt());
        AiImageDrawRequest drawRequest = new AiImageDrawRequest(req.getModelId(), AiImageScene.WHITE_BG,
                List.of(req.getImageUrl()), null, null, req.getCount(), null, background, null, null,
                req.getIdempotentKey());
        return aiImageDomain.create(accountId, drawRequest, pricing(AiImageScene.WHITE_BG));
    }

    private AiImageGenerateRes generateSingleScene(Long accountId, AiImageSceneGenerateReq req,
                                                    AiImageScene scene) {
        AiImageDrawRequest drawRequest = new AiImageDrawRequest(req.modelId(), scene, req.imageUrls(), null,
                req.itemDescription(), req.count(), null, null, req.ratio(), req.resolution(), req.idempotentKey());
        return aiImageDomain.create(accountId, drawRequest, pricing(scene));
    }

    @Override
    public AiImageGenerateRes generateSuit(Long accountId, AiImageSuitGenerateReq req) {
        AiImageSuitSpec suit = new AiImageSuitSpec(req.sceneImgCount(), req.sellPointImgCount(),
                req.detailImgNonWhiteBgCount(), req.detailImgWhiteBgCount(), req.aplusNum(), req.aplusProNum(),
                req.aplusProGenMobile(), req.sceneRefImageUrls(), req.aplusRefImageUrls(),
                req.outputLanguage() != null ? req.outputLanguage().getCode() : null);
        AiImageDrawRequest drawRequest = new AiImageDrawRequest(req.modelId(), AiImageScene.SUIT, req.imageUrls(), req.itemTitle(),
                req.itemDescription(), null, suit, null, req.ratio(), req.resolution(), req.idempotentKey());
        return aiImageDomain.create(accountId, drawRequest, pricing(AiImageScene.SUIT));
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

    /**
     * 读取各档单张定价
     *
     * @param scene 当前业务场景
     * @return 生图定价
     */
    private AiImagePricing pricing(AiImageScene scene) {
        AiMediaPriceCode sceneCode = scene == AiImageScene.WHITE_BG
                ? AiMediaPriceCode.WHITE_BG : AiMediaPriceCode.SCENE;
        AiMediaPriceDTO scenePrice = priceDomain.requireConfigured(sceneCode);
        AiMediaPriceDTO suitPrice = priceDomain.requireConfigured(AiMediaPriceCode.DETAIL_BALANCED);
        AiMediaPriceDTO aplusPrice = priceDomain.requireConfigured(AiMediaPriceCode.DETAIL_PRO);
        return new AiImagePricing(
                new AiImageUnitPrice(scenePrice.getUnitPrice(), scenePrice.getModelCost()),
                new AiImageUnitPrice(suitPrice.getUnitPrice(), suitPrice.getModelCost()),
                new AiImageUnitPrice(aplusPrice.getUnitPrice(), aplusPrice.getModelCost()));
    }
}
