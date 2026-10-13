package com.newzkl.platform.base.biz.ai.application.video.service;

import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateRes;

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
     * 推进未完成任务
     *
     * @param limit 单批处理上限
     * @return 推进任务数
     */
    int pollUnfinished(int limit);
}
