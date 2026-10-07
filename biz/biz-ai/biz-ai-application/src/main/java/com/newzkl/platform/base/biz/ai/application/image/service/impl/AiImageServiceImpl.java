package com.newzkl.platform.base.biz.ai.application.image.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.application.image.service.AiImageService;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageDomain;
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
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.common.core.ai.config.AiProperties;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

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

    @Override
    public AiImageWalletRes wallet(Long accountId) {
        AiImagePricing pricing = pricing();
        return new AiImageWalletRes(aiImageDomain.marketingBalance(accountId),
                pricing.scene().revenue(), pricing.suit().revenue(), pricing.aplus().revenue());
    }

    @Override
    public AiImageGenerateRes generateScene(Long accountId, AiImageSceneGenerateReq req) {
        return generateSingleScene(accountId, req, AiImageScene.SCENE);
    }

    @Override
    public AiImageGenerateRes generateWhiteBackground(Long accountId, AiImageSceneGenerateReq req) {
        return generateSingleScene(accountId, req, AiImageScene.WHITE_BG);
    }

    private AiImageGenerateRes generateSingleScene(Long accountId, AiImageSceneGenerateReq req,
                                                    AiImageScene scene) {
        AiImageDrawRequest drawRequest = new AiImageDrawRequest(req.modelId(), scene, req.imageUrls(), null,
                req.itemDescription(), req.count(), null, req.ratio(), req.resolution(), req.idempotentKey());
        return aiImageDomain.create(accountId, drawRequest, pricing());
    }

    @Override
    public AiImageGenerateRes generateSuit(Long accountId, AiImageSuitGenerateReq req) {
        AiImageSuitSpec suit = new AiImageSuitSpec(req.sceneImgCount(), req.sellPointImgCount(),
                req.detailImgNonWhiteBgCount(), req.detailImgWhiteBgCount(), req.aplusNum(), req.aplusProNum(),
                req.aplusProGenMobile(), req.sceneRefImageUrls(), req.aplusRefImageUrls(),
                req.outputLanguage() != null ? req.outputLanguage().getCode() : null);
        AiImageDrawRequest drawRequest = new AiImageDrawRequest(req.modelId(), AiImageScene.SUIT, req.imageUrls(), req.itemTitle(),
                req.itemDescription(), null, suit, req.ratio(), req.resolution(), req.idempotentKey());
        return aiImageDomain.create(accountId, drawRequest, pricing());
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
     * 读各档单张定价(营收 + 模型成本)
     *
     * @return 生图定价
     * @throws BusinessException 售价未配置时抛出, 避免零价空跑
     */
    private AiImagePricing pricing() {
        AiImagePricing pricing = new AiImagePricing(
                new AiImageUnitPrice(Money.of(aiProperties.getImageSceneUnitPrice()),
                        Money.of(aiProperties.getImageSceneUnitCost())),
                new AiImageUnitPrice(Money.of(aiProperties.getImageSuitUnitPrice()),
                        Money.of(aiProperties.getImageSuitUnitCost())),
                new AiImageUnitPrice(Money.of(aiProperties.getImageAplusUnitPrice()),
                        Money.of(aiProperties.getImageAplusUnitCost())));
        if (!pricing.scene().revenue().greaterThanZero() || !pricing.suit().revenue().greaterThanZero()) {
            throw new BusinessException(BaseErrorCode.SERVER, "生图单价未配置");
        }
        return pricing;
    }
}
