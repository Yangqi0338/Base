package com.newzkl.platform.base.biz.ai.application.image.service;

import com.newzkl.platform.base.biz.ai.model.image.AiImageBatchGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDetailPageBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDetailPageGenerateReq;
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

import java.util.List;

/**
 * AI 做图用例
 *
 * <p>对外表达供应商做图页所需的动作: 看模型、看钱包、按场景单次或批量发起生成</p>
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
     * @return 算力余额与各场景单价
     */
    AiImageWalletRes wallet(Long accountId);

    /**
     * 发起场景图（营销广告套图）任务
     *
     * @param accountId 账号 ID
     * @param req       场景图请求
     * @return 发起结果
     */
    AiImageGenerateRes generateScene(Long accountId, AiImageSceneGenerateReq req);

    /**
     * 批量发起场景图（营销广告套图）任务
     *
     * @param accountId 账号 ID
     * @param req       场景图批量请求
     * @return 批次号与逐任务发起结果
     */
    AiImageBatchGenerateRes generateSceneBatch(Long accountId, AiImageSceneBatchGenerateReq req);

    /**
     * 发起白底图（商品图文广告图）任务
     *
     * @param accountId 账号 ID
     * @param req       白底图请求
     * @return 发起结果
     */
    AiImageGenerateRes generateWhiteBackground(Long accountId, AiImageWhiteBackgroundGenerateReq req);

    /**
     * 批量发起白底图（商品图文广告图）任务
     *
     * @param accountId 账号 ID
     * @param req       白底图批量请求
     * @return 批次号与逐任务发起结果
     */
    AiImageBatchGenerateRes generateWhiteBackgroundBatch(Long accountId,
                                                         AiImageWhiteBackgroundBatchGenerateReq req);

    /**
     * 发起商品主图套图任务
     *
     * @param accountId 账号 ID
     * @param req       主图套图请求
     * @return 发起结果
     */
    AiImageGenerateRes generateMainImage(Long accountId, AiImageMainImageGenerateReq req);

    /**
     * 批量发起商品主图套图任务
     *
     * @param accountId 账号 ID
     * @param req       主图套图批量请求
     * @return 批次号与逐任务发起结果
     */
    AiImageBatchGenerateRes generateMainImageBatch(Long accountId, AiImageMainImageBatchGenerateReq req);

    /**
     * 发起商品详情页套图任务
     *
     * @param accountId 账号 ID
     * @param req       详情页套图请求
     * @return 发起结果
     */
    AiImageGenerateRes generateDetailPage(Long accountId, AiImageDetailPageGenerateReq req);

    /**
     * 批量发起商品详情页套图任务
     *
     * @param accountId 账号 ID
     * @param req       详情页套图批量请求
     * @return 批次号与逐任务发起结果
     */
    AiImageBatchGenerateRes generateDetailPageBatch(Long accountId, AiImageDetailPageBatchGenerateReq req);

    /**
     * 按批次号查询图片批次
     *
     * @param accountId 账号 ID
     * @param batchNo   批次号
     * @return 批次整体状态与逐任务记录
     */
    AiBatchRes batchResult(Long accountId, String batchNo);

    /**
     * 推进未完成生图任务（服务端轮询入口, 由调度任务调用）
     *
     * @param limit 单轮最多处理条数
     * @return 本轮进入终态的任务数
     */
    int pollUnfinished(int limit);
}
