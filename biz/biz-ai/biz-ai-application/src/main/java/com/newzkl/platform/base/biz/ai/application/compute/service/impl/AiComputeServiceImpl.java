package com.newzkl.platform.base.biz.ai.application.compute.service.impl;

import com.newzkl.platform.base.biz.ai.application.compute.service.AiComputeService;
import com.newzkl.platform.base.biz.ai.domain.adapt.api.AiComputeWalletApi;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeGiftCmd;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeGiftReq;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 算力运营用例实现
 *
 * @author Reach
 */
@Service
@RequiredArgsConstructor
public class AiComputeServiceImpl implements AiComputeService {

    private final AiComputeWalletApi computeWalletApi;

    @Override
    public void gift(AiComputeGiftReq req) {
        // TODO P1 赠送上限与审批审计: 超上限或无审批记录拒绝(PRD AC-12)
        String bizNo = String.valueOf(SnowflakeGenerator.getSnowflakeId());
        computeWalletApi.gift(new AiComputeGiftCmd(req.supplierId(), bizNo, req.compute(),
                "平台赠送算力: " + req.reason()));
    }
}
