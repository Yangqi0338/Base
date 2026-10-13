package com.newzkl.platform.base.biz.ai.action.controller;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.application.image.service.AiImageService;
import com.newzkl.platform.base.biz.ai.model.image.*;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskResultReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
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
//@RoleLimit(value = {AccountEnum.Identity.SUPPLIER})
@RequestMapping("/ai/image")
public class AiImageController {

    private final AiImageService aiImageService;

    /**
     * 查做图钱包概览（余额 + 各场景单价）
     *
     * @return 钱包概览
     */
    @PostMapping("/wallet")
    @ApiPending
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
    @ApiPending
    public PlatformResult<AiImageGenerateRes> generateScene(@Valid @RequestBody AiImageSceneGenerateReq req) {
        return PlatformResult.success(aiImageService.generateScene(requireAccountId(), req));
    }

    /**
     * 发起白底图（商品换背景）任务
     *
     * @param req 白底图请求
     * @return 任务发起结果
     */
    @PostMapping("/white-background/generate")
    public PlatformResult<AiImageGenerateRes> generateWhiteBackground(
            @Valid @RequestBody AiImageWhiteBackgroundGenerateReq req) {
        return PlatformResult.success(aiImageService.generateWhiteBackground(requireAccountId(), req));
    }

    /**
     * 发起商品详情页（商详套图）任务（余额不足时引导充值, 不调用模型）
     *
     * @param req 商详套图请求
     * @return 任务发起结果
     */
    @PostMapping("/suit/generate")
    @ApiPending
    public PlatformResult<AiImageGenerateRes> generateSuit(@Valid @RequestBody AiImageSuitGenerateReq req) {
        return PlatformResult.success(aiImageService.generateSuit(requireAccountId(), req));
    }

    /**
     * 查询生图任务结果（只读本地任务表, 生成中任务的终态由服务端轮询推进）
     *
     * @param req 任务号
     * @return 任务结果
     */
    @PostMapping("/result")
    public PlatformResult<AiImageTaskRes> result(@Valid @RequestBody AiTaskResultReq req) {
        return PlatformResult.success(aiImageService.result(requireAccountId(), req.getTaskNo()));
    }

    /**
     * 分页查询生图历史
     *
     * @param query 查询条件
     * @return 任务分页
     */
    @PostMapping("/page")
    @ApiPending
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
            throw new PlatformException(BaseErrorCode.USER_NOT_LOGIN.getCode(), "请先登录");
        }
        return accountId;
    }
}
