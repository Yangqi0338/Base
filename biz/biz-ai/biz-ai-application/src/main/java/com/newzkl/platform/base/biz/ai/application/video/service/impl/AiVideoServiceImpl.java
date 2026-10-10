package com.newzkl.platform.base.biz.ai.application.video.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.application.video.service.AiVideoService;
import com.newzkl.platform.base.biz.ai.domain.video.AiVideoDomain;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoRuntimeConfigDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoTaskRes;
import com.newzkl.platform.base.common.core.ai.config.AiProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * AI 生成视频应用服务实现
 */
@Service
@RequiredArgsConstructor
public class AiVideoServiceImpl implements AiVideoService {
    private final AiVideoDomain domain;
    private final AiProperties properties;

    @Override
    public AiVideoGenerateRes generate(Long accountId, AiVideoGenerateReq req) {
        return domain.create(accountId, req, runtime());
    }

    @Override
    public AiVideoTaskRes result(Long accountId, String taskNo) {
        return domain.queryResult(accountId, taskNo);
    }

    @Override
    public Page<AiVideoTaskRes> page(Long accountId, AiTaskQuery query) {
        return domain.page(accountId, query);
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
