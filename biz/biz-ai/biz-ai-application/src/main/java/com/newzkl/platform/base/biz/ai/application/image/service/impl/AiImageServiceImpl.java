package com.newzkl.platform.base.biz.ai.application.image.service.impl;

import com.newzkl.platform.base.biz.ai.application.image.service.AiImageService;
import com.newzkl.platform.base.biz.ai.domain.creation.AiCreationDomain;
import com.newzkl.platform.base.biz.ai.domain.image.AiImageDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageBackgroundSpec;
import com.newzkl.platform.base.biz.ai.model.image.AiImageBatchGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDetailPageBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDetailPageGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawRequest;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageMainImageBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageMainImageGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSceneBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSceneGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWalletRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWhiteBackgroundBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWhiteBackgroundGenerateReq;
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.biz.ai.model.task.AiBatchRes;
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
    private final AiCreationDomain aiCreationDomain;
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
        return aiImageDomain.create(accountId, sceneDrawRequest(req));
    }

    @Override
    public AiImageBatchGenerateRes generateSceneBatch(Long accountId, AiImageSceneBatchGenerateReq req) {
        List<AiImageDrawRequest> requests = req.getTasks().stream()
                .map(AiImageServiceImpl::sceneDrawRequest).toList();
        return aiImageDomain.createBatch(accountId, requests);
    }

    @Override
    public AiImageGenerateRes generateWhiteBackground(Long accountId, AiImageWhiteBackgroundGenerateReq req) {
        return aiImageDomain.create(accountId, whiteBackgroundDrawRequest(req));
    }

    @Override
    public AiImageBatchGenerateRes generateWhiteBackgroundBatch(Long accountId,
                                                                AiImageWhiteBackgroundBatchGenerateReq req) {
        List<AiImageDrawRequest> requests = req.getTasks().stream()
                .map(AiImageServiceImpl::whiteBackgroundDrawRequest).toList();
        return aiImageDomain.createBatch(accountId, requests);
    }

    @Override
    public AiImageGenerateRes generateMainImage(Long accountId, AiImageMainImageGenerateReq req) {
        return aiImageDomain.create(accountId, mainImageDrawRequest(req));
    }

    @Override
    public AiImageBatchGenerateRes generateMainImageBatch(Long accountId, AiImageMainImageBatchGenerateReq req) {
        List<AiImageDrawRequest> requests = req.getTasks().stream()
                .map(AiImageServiceImpl::mainImageDrawRequest).toList();
        return aiImageDomain.createBatch(accountId, requests);
    }

    @Override
    public AiImageGenerateRes generateDetailPage(Long accountId, AiImageDetailPageGenerateReq req) {
        return aiImageDomain.create(accountId, detailPageDrawRequest(req));
    }

    @Override
    public AiImageBatchGenerateRes generateDetailPageBatch(Long accountId, AiImageDetailPageBatchGenerateReq req) {
        List<AiImageDrawRequest> requests = req.getTasks().stream()
                .map(AiImageServiceImpl::detailPageDrawRequest).toList();
        return aiImageDomain.createBatch(accountId, requests);
    }

    @Override
    public AiBatchRes batchResult(Long accountId, String batchNo) {
        return aiCreationDomain.batchResult(accountId, batchNo, AiEnum.TaskBizType.IMAGE);
    }

    @Override
    public int pollUnfinished(int limit) {
        return aiImageDomain.pollUnfinished(limit, aiProperties.getImageTimeoutSeconds());
    }

    private static AiImageDrawRequest sceneDrawRequest(AiImageSceneGenerateReq req) {
        return new AiImageDrawRequest(req.getModelId(), AiEnum.ModelSceneCode.SCENE,
                req.getImageUrls(), req.getUserPrompt(), req.getLen(), req.getRatio(),
                req.getPeople(), null, null, req.getIdempotentKey(), req.getSpuId());
    }

    private static AiImageDrawRequest whiteBackgroundDrawRequest(AiImageWhiteBackgroundGenerateReq req) {
        return new AiImageDrawRequest(req.getModelId(), AiEnum.ModelSceneCode.WHITE_BG,
                List.of(req.getImageUrl()), null, 1, req.getRatio(),
                null, null, new AiImageBackgroundSpec(req.getPrompt()), req.getIdempotentKey(), req.getSpuId());
    }

    private static AiImageDrawRequest mainImageDrawRequest(AiImageMainImageGenerateReq req) {
        return new AiImageDrawRequest(req.getModelId(), AiEnum.ModelSceneCode.MAIN_IMAGE_SET,
                req.getImages(), null, 5, req.getRatio(),
                null, req.getUserInput(), null, req.getIdempotentKey(), req.getSpuId());
    }

    private static AiImageDrawRequest detailPageDrawRequest(AiImageDetailPageGenerateReq req) {
        return new AiImageDrawRequest(req.getModelId(), AiEnum.ModelSceneCode.DETAIL_PAGE_SET,
                List.of(req.getImageUrl()), req.getPrompt(), 5, null,
                null, null, null, req.getIdempotentKey(), req.getSpuId());
    }
}
