package com.newzkl.platform.base.biz.ai.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.application.image.service.AiImageService;
import com.newzkl.platform.base.biz.ai.model.image.AiImageGenerateRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSceneGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitGenerateReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageTaskRes;
import com.newzkl.platform.base.biz.ai.model.image.AiImageTaskResultReq;
import com.newzkl.platform.base.biz.ai.model.image.AiImageWalletRes;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 智能做图入口（供应商工作台）
 *
 * <p>主链路: 查钱包 → 传商品图+选场景发起生成 → 轮询结果 → 一键上架(复用既有上架链路)。
 * 消耗统一走营销金账户; 内容审核与平台 OSS 存储待接入</p>
 *
 * @author Reach
 */
@RestController
@RequiredArgsConstructor
@RoleLimit(value = {AccountEnum.Identity.SUPPLIER})
@RequestMapping("/ai/image")
public class AiImageController {

    private final AiImageService aiImageService;

    /**
     * 查做图钱包概览（余额 + 各场景单价）
     *
     * @return 钱包概览
     */
    @PostMapping("/wallet")
    public PlatformResult<AiImageWalletRes> wallet() {
        return PlatformResult.success(aiImageService.wallet(requireAccountId()));
    }

    /**
     * 发起场景图任务（余额不足时引导充值, 不调用模型）
     *
     * @param req 场景图请求
     * @return 任务发起结果
     */
    @PostMapping("/scene/generate")
    public PlatformResult<AiImageGenerateRes> generateScene(@Valid @RequestBody AiImageSceneGenerateReq req) {
        return PlatformResult.success(aiImageService.generateScene(requireAccountId(), req));
    }

    /**
     * 发起商品套图任务（余额不足时引导充值, 不调用模型）
     *
     * @param req 套图请求
     * @return 任务发起结果
     */
    @PostMapping("/suit/generate")
    public PlatformResult<AiImageGenerateRes> generateSuit(@Valid @RequestBody AiImageSuitGenerateReq req) {
        return PlatformResult.success(aiImageService.generateSuit(requireAccountId(), req));
    }

    /**
     * 查询生图任务结果（生成中回源供应商, 失败自动返还营销金）
     *
     * @param req 任务号
     * @return 任务结果
     */
    @PostMapping("/result")
    public PlatformResult<AiImageTaskRes> result(@Valid @RequestBody AiImageTaskResultReq req) {
        return PlatformResult.success(aiImageService.result(requireAccountId(), req.taskNo()));
    }

    /**
     * 分页查询生图历史
     *
     * @param query 查询条件
     * @return 任务分页
     */
    @PostMapping("/page")
    public PlatformResult<Page<AiImageTaskRes>> page(@Valid @RequestBody AiTaskQuery query) {
        return PlatformResult.success(aiImageService.page(requireAccountId(), query));
    }

    /**
     * 取当前登录账号
     *
     * @return 账号 ID
     */
    private Long requireAccountId() {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            throw new BusinessException(BaseErrorCode.USER_NOT_LOGIN, "请先登录");
        }
        return accountId;
    }
}
