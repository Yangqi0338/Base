package com.newzkl.platform.base.biz.ai.application.image.service;

import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSceneGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWalletRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWhiteBackgroundGenerateReq;
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;

import java.util.List;

/**
 * AI 做图用例
 *
 * <p>对外表达供应商做图页所需的四个动作: 看钱包、发起三种场景生成</p>
 */
public interface AiImageService {

    /**
     * 查做图页可用模型与场景配置
     *
     * @return 可用模型列表, 含各已启用场景的出图参数与扩展配置
     */
    List<AiModelConfigRes> modelList();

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
     * 推进未完成生图任务（服务端轮询入口, 由调度任务调用）
     *
     * @param limit 单轮最多处理条数
     * @return 本轮进入终态的任务数
     */
    int pollUnfinished(int limit);
}
