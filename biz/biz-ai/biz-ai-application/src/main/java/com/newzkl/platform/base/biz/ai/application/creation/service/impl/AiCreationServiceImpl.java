package com.newzkl.platform.base.biz.ai.application.creation.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.application.creation.service.AiCreationService;
import com.newzkl.platform.base.biz.ai.domain.creation.AiCreationDomain;
import com.newzkl.platform.base.biz.ai.model.task.AiCreationRecordRes;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * AI 创作记录用例实现
 *
 * <p>应用层只做用例编排, 装配规则下沉 {@link AiCreationDomain}</p>
 */
@Service
@RequiredArgsConstructor
public class AiCreationServiceImpl implements AiCreationService {

    private final AiCreationDomain aiCreationDomain;

    @Override
    public Page<AiCreationRecordRes> page(Long accountId, AiTaskQuery query) {
        return aiCreationDomain.page(accountId, query);
    }

    @Override
    public AiCreationRecordRes result(Long accountId, String taskNo) {
        return aiCreationDomain.result(accountId, taskNo);
    }
}