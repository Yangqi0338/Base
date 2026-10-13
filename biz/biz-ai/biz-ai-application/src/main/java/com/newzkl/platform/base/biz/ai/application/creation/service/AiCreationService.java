package com.newzkl.platform.base.biz.ai.application.creation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.model.task.AiCreationRecordRes;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;

/**
 * AI 创作记录用例
 *
 * <p>对外表达创作记录页所需的两个动作: 分页翻记录、按任务号查记录</p>
 */
public interface AiCreationService {

    /**
     * 分页查询创作记录
     *
     * @param accountId 账号 ID
     * @param query     查询条件
     * @return 创作记录分页
     */
    Page<AiCreationRecordRes> page(Long accountId, AiTaskQuery query);

    /**
     * 按任务号查询单条创作记录
     *
     * @param accountId 账号 ID
     * @param taskNo    本平台任务号
     * @return 创作记录
     */
    AiCreationRecordRes result(Long accountId, String taskNo);
}