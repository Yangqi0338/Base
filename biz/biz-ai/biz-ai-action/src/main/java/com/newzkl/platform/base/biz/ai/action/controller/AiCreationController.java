package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.application.creation.service.AiCreationService;
import com.newzkl.platform.base.biz.ai.model.task.AiCreationRecordRes;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskResultReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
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
 * AI 创作记录入口（供应商工作台）
 *
 * <p>生图与生视频任务混排展示: 分页查询创作记录、按任务号查单条;
 * 结果为只读查询, 生成与轮询由各能力入口负责</p>
 *
 * @author Reach
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/ai/creation")
@RoleLimit(client = {AccountEnum.Client.SUPPLIER})
public class AiCreationController {

    private final AiCreationService aiCreationService;

    /**
     * 分页查询创作记录
     *
     * @param query 查询条件, 业务类型为空即混排生图与生视频
     * @return 创作记录分页
     */
    @PostMapping("/page")
    public PlatformResult<Page<AiCreationRecordRes>> page(@Valid @RequestBody AiTaskQuery query) {
        return PlatformResult.success(aiCreationService.page(requireAccountId(), query));
    }

    /**
     * 按任务号查询单条创作记录
     *
     * @param req 平台任务号
     * @return 创作记录
     */
    @PostMapping("/result")
    public PlatformResult<AiCreationRecordRes> result(@Valid @RequestBody AiTaskResultReq req) {
        return PlatformResult.success(aiCreationService.result(requireAccountId(), req.getTaskNo()));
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