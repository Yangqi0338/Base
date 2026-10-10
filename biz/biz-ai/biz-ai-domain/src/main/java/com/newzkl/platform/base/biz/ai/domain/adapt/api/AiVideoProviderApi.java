package com.newzkl.platform.base.biz.ai.domain.adapt.api;

import com.newzkl.platform.base.biz.ai.model.video.AiVideoProviderResultDTO;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoSubmitCommand;

/**
 * 视频生成供应商端口
 */
public interface AiVideoProviderApi {
    /**
     * 首次提交生成请求
     * @param command 实际提交参数
     * @return 受理结果
     */
    AiVideoProviderResultDTO submitOnce(AiVideoSubmitCommand command);
    /**
     * 查询供应商任务
     * @param providerTaskId 供应商任务号
     * @return 生成结果
     */
    AiVideoProviderResultDTO query(Long providerTaskId);
}
