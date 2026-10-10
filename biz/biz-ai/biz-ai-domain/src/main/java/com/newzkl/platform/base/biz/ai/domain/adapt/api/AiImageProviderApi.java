package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawResult;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSubmitResult;

/**
 * 生图绘制端口
 *
 * <p>对接第三方生图服务: 提交任务拿供应商任务号, 按任务号轮询结果;
 * 协议细节由实现(基础设施层)承担</p>
 */
public interface AiImageProviderApi {

    /**
     * 提交生图任务
     *
     * @param command 绘制指令
     * @return 供应商任务号与调用追踪号
     */
    AiImageSubmitResult submit(AiImageDrawCommand command);

    /**
     * 查询生图任务结果
     *
     * @param providerTaskId 供应商任务号
     * @return 查询结果
     */
    AiImageDrawResult query(Long providerTaskId);
}
