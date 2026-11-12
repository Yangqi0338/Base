package com.newzkl.platform.base.biz.ai.action.controller;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.ai.application.image.service.AiImageDesignService;
import com.newzkl.platform.base.biz.ai.application.image.service.AiImageService;
import com.newzkl.platform.base.biz.ai.model.image.*;
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.common.core.ai.config.AiProperties;
import com.newzkl.platform.base.common.core.ai.sse.AiSseEmitter;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;

/**
 * AI 智能做图入口（供应商工作台）
 *
 * <p>主链路: 查钱包 → 传商品图+选场景发起生成; 生图结果与历史统一由创作记录入口提供
 * 消耗统一走算力账户; 内容审核与平台 OSS 存储待接入</p>
 *
 * @author Reach
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RoleLimit(client = {AccountEnum.Client.SUPPLIER})
@RequestMapping("/ai/image")
public class AiImageController {

    private final AiImageService aiImageService;
    private final AiImageDesignService aiImageDesignService;

    /**
     * 查做图页可用模型与场景配置
     *
     * <p>做图页下拉取数口径: 模型按场景取用, 场景能力参数含出图画幅、出图数量上限、出图宽高上限、
     * 文本内容上限, 扩展配置含场景图人群策略开关;
     * 无可用模型时返回空列表, 前端按场景显示暂无数据并置灰生成按钮</p>
     *
     * @return 可用模型列表
     */
    @PostMapping("/model/list")
    @ApiPending
    public PlatformResult<List<AiModelConfigRes>> modelList() {
        return PlatformResult.success(aiImageService.modelList());
    }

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
     * 发起白底图（商品图文广告图）任务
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
     * 发起商品主图套图任务（余额不足时引导充值, 不调用模型）
     *
     * @param req 主图套图请求
     * @return 任务发起结果
     */
    @PostMapping("/main-image/generate")
    @ApiPending
    public PlatformResult<AiImageGenerateRes> generateMainImage(
            @Valid @RequestBody AiImageMainImageGenerateReq req) {
        return PlatformResult.success(aiImageService.generateMainImage(requireAccountId(), req));
    }

    /**
     * 发起商品详情页套图任务（余额不足时引导充值, 不调用模型）
     *
     * @param req 详情页套图请求
     * @return 任务发起结果
     */
    @PostMapping("/detail-page/generate")
    @ApiPending
    public PlatformResult<AiImageGenerateRes> generateDetailPage(
            @Valid @RequestBody AiImageDetailPageGenerateReq req) {
        return PlatformResult.success(aiImageService.generateDetailPage(requireAccountId(), req));
    }

    /**
     * 图片设计生图（SSE，推理文案 + 图片结果）
     *
     * @param req 图片设计请求
     * @return SSE 流
     */
    @PostMapping(value = "/design/generate", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @ApiPending
    public SseEmitter designGenerate(@Valid @RequestBody AiImageDesignGenerateReq req) {
        AiSseEmitter sse = new AiSseEmitter(designTimeoutMs());
        Long accountId = SecurityUtils.getAccountId();
        sse.submit(() -> {
            sse.startHeartbeat(15_000L);
            try {
                if (accountId == null) {
                    sse.sendError("请先登录");
                    sse.sendDone();
                    return;
                }
                AiImageDesignResult result = aiImageDesignService.design(accountId, req, delta -> {
                    try {
                        sse.sendDelta(delta);
                    } catch (IOException ignored) {
                    }
                });
                if (StrUtil.isNotBlank(result.imageUrl())) {
                    try {
                        sse.sendImage(result.imageUrl(), result.width(), result.height(), result.alt());
                    } catch (IOException ignored) {
                    }
                } else if (StrUtil.isNotBlank(result.message())) {
                    try {
                        sse.sendError(result.message());
                    } catch (IOException ignored) {
                    }
                }
                sse.sendDone();
            } catch (BusinessException | PlatformException e) {
                try {
                    sse.sendError(e.getMessage());
                } catch (IOException ignored) {
                }
                sse.sendDone();
            } catch (Exception e) {
                log.error("图片设计失败: accountId={}", accountId, e);
                try {
                    sse.sendError("图片生成失败，请稍后重试");
                } catch (IOException ignored) {
                }
                sse.sendDone();
            }
        });
        return sse;
    }

    /**
     * 图片设计 SSE 超时（文本预算 + 网关超时 + 转存预算 + 缓冲）
     *
     * @return 超时毫秒数
     */
    private static long designTimeoutMs() {
        return (AiProperties.Image.timeoutSeconds + 150L) * 1000L;
    }

    /**
     * 取当前登录账号
     *
     * @return 账号 ID
     */
    private Long requireAccountId() {
        Long accountId = SecurityUtils.getAccountId();
        ThrowsException.isTrue(accountId == null, BaseErrorCode.USER_NOT_LOGIN.getCode(), "请先登录");
        return accountId;
    }
}