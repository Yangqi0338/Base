package com.newzkl.platform.base.biz.ai.action.controller;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.calllog.AiTaskCallLogDomain;
import com.newzkl.platform.base.biz.ai.model.calllog.AiTaskCallLogQuery;
import com.newzkl.platform.base.biz.ai.model.calllog.AiTaskCallLogRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 调用日志入口（平台运营）
 *
 * <p>数字中台 AI 工作台「日志」页: 按调用时间/供应商/状态/模型/场景筛选生图与生视频的模型调用流水</p>
 *
 * @author Reach
 */
@RestController
@RequiredArgsConstructor
@RoleLimit(value = {AccountEnum.Identity.PLATFORM})
@RequestMapping("/ai/log")
public class AiTaskCallLogController {

    private final AiTaskCallLogDomain callLogDomain;

    /**
     * 分页查询调用日志
     *
     * @param query 筛选与分页条件
     * @return 日志分页
     */
    @PostMapping("/page")
    @ApiPending
    public PlatformResult<Page<AiTaskCallLogRes>> page(@Valid @RequestBody AiTaskCallLogQuery query) {
        return PlatformResult.success(callLogDomain.page(query));
    }
}
