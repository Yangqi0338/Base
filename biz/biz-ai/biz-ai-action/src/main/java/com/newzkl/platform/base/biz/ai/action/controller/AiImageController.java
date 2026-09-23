package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.biz.ai.application.image.service.AiImageService;
import com.newzkl.platform.base.biz.ai.model.compute.AiComputeWalletRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateRes;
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
 * AI 智能做图端点（供应商传商品图选场景出图，算力钱包余额判断与预扣串联）
 *
 * @author Reach
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RoleLimit(value = {AccountEnum.Identity.SUPPLIER})
@RequestMapping("/ai/image")
public class AiImageController {

    private final AiImageService aiImageService;

    /**
     * 发起 AI 生图
     *
     * <p>余额不足返回业务异常引导充值(不预扣不调模型);
     * 预扣后提交异常自动返还算力, 响应携带受理后余额</p>
     */
    @PostMapping("/generate")
    public PlatformResult<AiImageGenerateRes> generate(@Valid @RequestBody AiImageGenerateReq req) {
        return PlatformResult.success(aiImageService.generate(req));
    }

    /**
     * 查询算力钱包
     *
     * <p>做图页进入时调用: 返回当前供应商算力余额与生图/生视频单次消耗</p>
     */
    @PostMapping("/wallet")
    public PlatformResult<AiComputeWalletRes> wallet() {
        return PlatformResult.success(aiImageService.wallet());
    }
}
