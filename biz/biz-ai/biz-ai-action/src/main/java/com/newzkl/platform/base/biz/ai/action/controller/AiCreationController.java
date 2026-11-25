package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.creation.AiCreationDomain;
import com.newzkl.platform.base.biz.ai.model.task.AiBatchQueryReq;
import com.newzkl.platform.base.biz.ai.model.task.AiBatchRes;
import com.newzkl.platform.base.biz.ai.model.task.AiCreationRecordRes;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskQuery;
import com.newzkl.platform.base.biz.ai.model.task.AiTaskResultReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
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
 * <p>生图与生视频任务混排展示: 分页查询创作记录、按任务号查单条、按批次号查批次;
 * 结果为只读查询, 生成与轮询由各能力入口负责</p>
 *
 * @author Reach
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/ai/creation")
@RoleLimit(client = {AccountEnum.Client.SUPPLIER})
public class AiCreationController {

    private final AiCreationDomain aiCreationDomain;

    /**
     * 分页查询创作记录
     *
     * @param query 查询条件, 业务类型为空即混排生图与生视频
     * @return 创作记录分页
     */
    @PostMapping("/page")
    public PlatformResult<Page<AiCreationRecordRes>> page(@Valid @RequestBody AiTaskQuery query) {
        return PlatformResult.success(aiCreationDomain.page(SecurityUtils.getAccountId(), query));
    }

    /**
     * 按任务号查询单条创作记录
     *
     * @param req 平台任务号
     * @return 创作记录
     */
    @PostMapping("/result")
    public PlatformResult<AiCreationRecordRes> result(@Valid @RequestBody AiTaskResultReq req) {
        return PlatformResult.success(aiCreationDomain.result(SecurityUtils.getAccountId(), req.getTaskNo()));
    }

    /**
     * 按批次号查询批次整体与子任务状态
     *
     * <p>图片与视频共用; 批次号全局唯一, 不区分业务类型</p>
     *
     * @param req 批次号
     * @return 批次整体状态与逐任务记录
     */
    @PostMapping("/batch/result")
    public PlatformResult<AiBatchRes> batchResult(@Valid @RequestBody AiBatchQueryReq req) {
        return PlatformResult.success(aiCreationDomain.batchResult(SecurityUtils.getAccountId(), req.getBatchNo()));
    }
}