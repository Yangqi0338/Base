package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.biz.ai.application.video.service.AiVideoService;
import com.newzkl.platform.base.biz.ai.model.model.AiModelConfigRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoBatchGenerateReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoBatchGenerateRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoBatchQueryReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoBatchRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoWalletRes;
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

import java.util.List;

/**
 * AI 生成视频接口
 *
 * <p>只负责视频任务发起; 视频结果与历史统一由创作记录入口提供</p>
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/ai/video")
//TODO
@RoleLimit(client = {AccountEnum.Client.SUPPLIER})
public class AiVideoController {
    private final AiVideoService service;

    /**
     * 查视频页可用模型与场景配置
     *
     * <p>只含运行中视频模型与其已启用场景, 无可用模型时返回空列表,
     * 前端据此置灰生成按钮</p>
     *
     * @return 可用模型列表
     */
    @PostMapping("/model/list")
    public PlatformResult<List<AiModelConfigRes>> modelList() {
        return PlatformResult.success(service.modelList());
    }

    /**
     * 查视频生成钱包概览（余额 + 各分辨率单价）
     *
     * @return 钱包概览
     */
    @PostMapping("/wallet")
    public PlatformResult<AiVideoWalletRes> wallet() {
        return PlatformResult.success(service.wallet(SecurityUtils.getAccountId()));
    }

    /**
     * 创建视频任务
     *
     * @param req 视频生成参数
     * @return 创建结果或友好拒绝
     */
    @PostMapping("/generate")
    public PlatformResult<AiVideoGenerateRes> generate(@Valid @RequestBody AiVideoGenerateReq req) {
        AiVideoGenerateRes result = service.generate(SecurityUtils.getAccountId(), req);
        if (result != null && result.getTaskNo() == null) {
            return PlatformResult.fail(result, result.getMessage());
        }
        return PlatformResult.success(result);
    }

    /**
     * 批量创建视频任务
     *
     * @param req 批量视频生成参数
     * @return 批次号与逐任务创建结果
     */
    @PostMapping("/batch/generate")
    public PlatformResult<AiVideoBatchGenerateRes> generateBatch(@Valid @RequestBody AiVideoBatchGenerateReq req) {
        return PlatformResult.success(service.generateBatch(SecurityUtils.getAccountId(), req));
    }

    /**
     * 按批次号查询视频批次
     *
     * @param req 批次号
     * @return 批次整体状态与逐任务记录
     */
    @PostMapping("/batch/result")
    public PlatformResult<AiVideoBatchRes> batchResult(@Valid @RequestBody AiVideoBatchQueryReq req) {
        return PlatformResult.success(service.batchResult(SecurityUtils.getAccountId(), req.getBatchNo()));
    }
}
