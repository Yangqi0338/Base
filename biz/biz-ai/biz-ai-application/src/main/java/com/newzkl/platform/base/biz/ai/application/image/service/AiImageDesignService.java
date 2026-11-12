package com.newzkl.platform.base.biz.ai.application.image.service;

import com.newzkl.platform.base.biz.ai.model.image.AiImageDesignGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDesignResult;

import java.util.function.Consumer;

/**
 * 图片设计生图用例
 *
 * <p>同步执行: 先回调推理文案, 再走生图任务、扣费、转存与调用日志链路</p>
 */
public interface AiImageDesignService {

    /**
     * 图片设计生图
     *
     * @param accountId 账号 ID
     * @param req       生图请求
     * @param onDelta   推理文案增量回调(发送失败不阻断生图)
     * @return 生图结果
     */
    AiImageDesignResult design(Long accountId, AiImageDesignGenerateReq req, Consumer<String> onDelta);
}
