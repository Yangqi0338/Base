package com.newzkl.platform.base.biz.ai.application.image.service;

import com.newzkl.platform.base.biz.ai.model.compute.AiComputeWalletRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateRes;

/**
 * AI 生图用例（余额判断、算力预扣与提交异常返还的编排）
 *
 * @author Reach
 */
public interface AiImageService {

    /**
     * 查询当前供应商算力钱包
     *
     * <p>返回余额与当前生图/生视频单价, 供做图页展示与余额预警</p>
     *
     * @return 算力钱包展示出参
     */
    AiComputeWalletRes wallet();

    /**
     * 发起 AI 生图
     *
     * <p>主流程: 余额判断 → 算力预扣 → 调用生图服务 → 提交异常同步返还。
     * 余额不足抛业务异常引导充值, 不预扣不调模型</p>
     *
     * @param req 生图请求(幂等键 / 商品图 / 场景)
     * @return 受理结果(含受理后余额与返还标记)
     */
    AiImageGenerateRes generate(AiImageGenerateReq req);
}
