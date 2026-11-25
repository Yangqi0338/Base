package com.newzkl.platform.base.biz.ai.application.video.service.impl;

import com.newzkl.platform.base.biz.ai.application.video.service.AiVideoService;
import com.newzkl.platform.base.biz.ai.domain.creation.AiCreationDomain;
import com.newzkl.platform.base.biz.ai.domain.video.AiVideoDomain;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.biz.ai.model.task.AiBatchRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoBatchGenerateRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoRuntimeConfigDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoWalletRes;
import com.newzkl.platform.base.common.core.ai.config.AiProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * AI 生成视频应用服务实现
 */
@Service
@RequiredArgsConstructor
public class AiVideoServiceImpl implements AiVideoService {
    private final AiVideoDomain domain;
    private final AiCreationDomain creationDomain;
    private final AiProperties properties;

    @Override
    public List<AiModelConfigRes> modelList() {
        return domain.availableModels();
    }

    @Override
    public AiVideoWalletRes wallet(Long accountId) {
        return domain.wallet(accountId);
    }

    @Override
    public AiVideoGenerateRes generate(Long accountId, AiVideoGenerateReq req) {
        return domain.create(accountId, req, runtime());
    }

    @Override
    public AiVideoBatchGenerateRes generateBatch(Long accountId, AiVideoBatchGenerateReq req) {
        return domain.createBatch(accountId, req, runtime());
    }

    @Override
    public AiBatchRes batchResult(Long accountId, String batchNo) {
        return creationDomain.batchResult(accountId, batchNo, AiEnum.TaskBizType.VIDEO);
    }

    @Override
    public int pollUnfinished(int limit) {
        AiVideoRuntimeConfigDTO runtime = runtime();
        runtime.setBatchSize(Math.max(1, Math.min(limit, runtime.getBatchSize())));
        return domain.advance(runtime);
    }

    private AiVideoRuntimeConfigDTO runtime() {
        AiVideoRuntimeConfigDTO runtime = new AiVideoRuntimeConfigDTO();
        runtime.setPollSeconds(Math.max(30, properties.getVideoPollSeconds()));
        runtime.setLeaseSeconds(Math.max(900, properties.getVideoLeaseSeconds()));
        runtime.setBatchSize(Math.max(1, properties.getVideoBatchSize()));
        return runtime;
    }
}
