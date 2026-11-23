package com.newzkl.platform.base.biz.ai.application.video.service;

import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoBatchGenerateRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoBatchRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoWalletRes;

import java.util.List;

/**
 * AI 生成视频应用服务
 */
public interface AiVideoService {

    /**
     * 查视频页可用模型与场景配置
     *
     * @return 可用模型列表, 含已启用场景的视频参数
     */
    List<AiModelConfigRes> modelList();

    /**
     * 查视频生成钱包概览
     *
     * @param accountId 当前账号
     * @return 余额与各分辨率档单价
     */
    AiVideoWalletRes wallet(Long accountId);

    /**
     * 创建视频任务
     *
     * @param accountId 当前账号
     * @param req 生成参数
     * @return 创建结果或友好拒绝
     */
    AiVideoGenerateRes generate(Long accountId, AiVideoGenerateReq req);

    /**
     * 批量创建视频任务
     *
     * @param accountId 当前账号
     * @param req       批量生成参数
     * @return 批次号与逐任务创建结果
     */
    AiVideoBatchGenerateRes generateBatch(Long accountId, AiVideoBatchGenerateReq req);

    /**
     * 按批次号查询视频批次
     *
     * @param accountId 当前账号
     * @param batchNo   批次号
     * @return 批次整体状态与逐任务记录
     */
    AiVideoBatchRes batchResult(Long accountId, String batchNo);

    /**
     * 推进未完成任务
     *
     * @param limit 单批处理上限
     * @return 推进任务数
     */
    int pollUnfinished(int limit);
}
