package com.newzkl.platform.base.biz.ai.application.video.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoTaskRes;

/**
 * AI 生成视频应用服务
 */
public interface AiVideoService {
    /**
     * 创建视频任务
     *
     * @param accountId 当前账号
     * @param req 生成参数
     * @return 创建结果或友好拒绝
     */
    AiVideoGenerateRes generate(Long accountId, AiVideoGenerateReq req);

    /**
     * 查询任务结果
     *
     * @param accountId 当前账号
     * @param taskNo 平台任务号
     * @return 视频任务结果
     */
    AiVideoTaskRes result(Long accountId, String taskNo);

    /**
     * 分页查询任务
     *
     * @param accountId 当前账号
     * @param query 查询条件
     * @return 视频任务分页
     */
    Page<AiVideoTaskRes> page(Long accountId, AiTaskQuery query);

    /**
     * 推进未完成任务
     *
     * @param limit 单批处理上限
     * @return 推进任务数
     */
    int pollUnfinished(int limit);
}
