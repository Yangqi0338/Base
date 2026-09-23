package com.newzkl.platform.base.biz.ai.application.compute.service;

import com.newzkl.platform.base.biz.ai.model.compute.AiComputeGiftReq;

/**
 * 算力运营用例（平台向供应商赠送算力）
 *
 * @author Reach
 */
public interface AiComputeService {

    /**
     * 平台赠送算力
     *
     * <p>赠送单号幂等, 重复请求仅入账一次; 动账落平台赠送类型</p>
     *
     * @param req 赠送请求(供应商 / 算力值 / 事由)
     */
    void gift(AiComputeGiftReq req);
}
