package com.newzkl.platform.base.biz.ai.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.application.video.service.AiVideoService;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskResultReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateReq;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoGenerateRes;
import com.newzkl.platform.base.biz.ai.model.video.AiVideoTaskRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 生成视频接口
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/ai/video")
@RoleLimit({AccountEnum.Identity.SUPPLIER})
public class AiVideoController {
    private final AiVideoService service;

    /**
     * 创建视频任务
     *
     * @param req 视频生成参数
     * @return 创建结果或友好拒绝
     */
    @PostMapping("/generate")
    public PlatformResult<AiVideoGenerateRes> generate(@Valid @RequestBody AiVideoGenerateReq req) {
        AiVideoGenerateRes result = service.generate(requireAccountId(), req);
        if (result != null && result.getTaskNo() == null) {
            return PlatformResult.fail(result, result.getMessage());
        }
        return PlatformResult.success(result);
    }

    /**
     * 查询视频任务结果
     *
     * @param req 平台任务号
     * @return 当前账号的视频任务结果
     */
    @PostMapping("/result")
    public PlatformResult<AiVideoTaskRes> result(@Valid @RequestBody AiTaskResultReq req) {
        return PlatformResult.success(service.result(requireAccountId(), req.getTaskNo()));
    }

    /**
     * 分页查询视频任务
     *
     * @param query 分页条件
     * @return 当前账号的视频任务分页
     */
    @PostMapping("/page")
    public PlatformResult<Page<AiVideoTaskRes>> page(@Valid @RequestBody AiTaskQuery query) {
        return PlatformResult.success(service.page(requireAccountId(), query));
    }

    private Long requireAccountId() {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            throw new PlatformException(BaseErrorCode.USER_NOT_LOGIN.getCode(), "请先登录");
        }
        return accountId;
    }
}
