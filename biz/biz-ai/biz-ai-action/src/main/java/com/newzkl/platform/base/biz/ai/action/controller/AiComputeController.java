package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.biz.ai.application.compute.service.AiComputeService;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeGiftReq;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 算力运营端点（平台向供应商赠送算力的运营入口）
 *
 * @author Reach
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RoleLimit(value = {AccountEnum.Identity.PLATFORM})
@RequestMapping("/ai/compute")
public class AiComputeController {

    private final AiComputeService aiComputeService;

    /**
     * 平台赠送算力
     *
     * <p>赠送单号幂等, 重复请求仅入账一次; 动账明细落平台赠送类型</p>
     */
    @PostMapping("/gift")
    public PlatformResult<Void> gift(@Valid @RequestBody AiComputeGiftReq req) {
        aiComputeService.gift(req);
        return PlatformResult.success();
    }
}
