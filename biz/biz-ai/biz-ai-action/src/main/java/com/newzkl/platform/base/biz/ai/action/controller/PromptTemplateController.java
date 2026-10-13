package com.newzkl.platform.base.biz.ai.action.controller;

import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.template.PromptTemplateDomain;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateCreateReq;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplatePageQuery;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateRecommendQuery;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateRes;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateStatusReq;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 提示词模板管理入口
 */
@RestController
@RequiredArgsConstructor
@RoleLimit(value = {AccountEnum.Identity.PLATFORM})
@RequestMapping("/ai/prompt-template")
public class PromptTemplateController {

    private final PromptTemplateDomain domain;

    /**
     * 新增或编辑提示词模板
     *
     * @param req 模板内容
     * @return 新模板主键
     */
    @PostMapping("/save")
    @ApiPending
    public PlatformResult<Long> save(@Valid @RequestBody PromptTemplateCreateReq req) {
        return PlatformResult.success(domain.save(req));
    }

    /**
     * 分页查询提示词模板
     *
     * @param query 筛选与分页条件
     * @return 模板分页
     */
    @PostMapping("/page")
    @ApiPending
    public PlatformResult<Page<PromptTemplateRes>> page(@Valid @RequestBody PromptTemplatePageQuery query) {
        return PlatformResult.success(domain.page(query));
    }

    /**
     * 启用提示词模板
     *
     * @param req 模板主键
     */
    @PostMapping("/enable")
    @ApiPending
    public PlatformResult<Void> enable(@Valid @RequestBody PromptTemplateStatusReq req) {
        domain.enable(req);
        return PlatformResult.success();
    }

    /**
     * 停用提示词模板
     *
     * @param req 模板主键
     */
    @PostMapping("/disable")
    @ApiPending
    public PlatformResult<Void> disable(@Valid @RequestBody PromptTemplateStatusReq req) {
        domain.disable(req);
        return PlatformResult.success();
    }

    /**
     * 逻辑删除提示词模板
     *
     * @param req 模板主键
     */
    @PostMapping("/delete")
    @ApiPending
    public PlatformResult<Void> delete(@Valid @RequestBody PromptTemplateStatusReq req) {
        domain.delete(req);
        return PlatformResult.success();
    }

    /**
     * 查询 AI 使用场景的启用推荐提示词
     *
     * @param query 推荐条件
     * @return 推荐模板列表
     */
    @RoleLimit(value = {AccountEnum.Identity.SUPPLIER})
    @PostMapping("/recommend")
    @ApiPending
    public PlatformResult<List<PromptTemplateRes>> recommend(@Valid @RequestBody PromptTemplateRecommendQuery query) {
        return PlatformResult.success(domain.recommend(query));
    }
}
