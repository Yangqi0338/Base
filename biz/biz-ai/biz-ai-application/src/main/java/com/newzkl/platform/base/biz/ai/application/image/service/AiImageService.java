package com.newzkl.platform.base.biz.ai.application.image.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSceneGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageTaskRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWalletRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWhiteBackgroundGenerateReq;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;

/**
 * AI 做图用例
 *
 * <p>对外表达供应商做图页所需的四个动作: 看钱包、发起生成、查结果、翻历史</p>
 */
public interface AiImageService {

    /**
     * 查做图钱包概览
     *
     * @param accountId 账号 ID
     * @return 营销金余额与各场景单价
     */
    AiImageWalletRes wallet(Long accountId);

    /**
     * 发起场景图任务
     *
     * @param accountId 账号 ID
     * @param req       场景图请求
     * @return 发起结果
     */
    AiImageGenerateRes generateScene(Long accountId, AiImageSceneGenerateReq req);

    /**
     * 发起白底图（商品换背景）任务
     *
     * @param accountId 账号 ID
     * @param req       白底图请求
     * @return 发起结果
     */
    AiImageGenerateRes generateWhiteBackground(Long accountId, AiImageWhiteBackgroundGenerateReq req);

    /**
     * 发起商品详情页（商详套图）任务
     *
     * @param accountId 账号 ID
     * @param req       商详套图请求
     * @return 发起结果
     */
    AiImageGenerateRes generateSuit(Long accountId, AiImageSuitGenerateReq req);

    /**
     * 查询生图任务结果
     *
     * @param accountId 账号 ID
     * @param taskNo    本平台任务号
     * @return 任务结果
     */
    AiImageTaskRes result(Long accountId, String taskNo);

    /**
     * 推进未完成生图任务（服务端轮询入口, 由调度任务调用）
     *
     * @param limit 单轮最多处理条数
     * @return 本轮进入终态的任务数
     */
    int pollUnfinished(int limit);

    /**
     * 分页查询生图历史
     *
     * @param accountId 账号 ID
     * @param query     查询条件
     * @return 任务分页
     */
    Page<AiImageTaskRes> page(Long accountId, AiTaskQuery query);
}
