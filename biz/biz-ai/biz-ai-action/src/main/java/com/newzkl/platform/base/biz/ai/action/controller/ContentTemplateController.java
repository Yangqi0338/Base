package com.newzkl.platform.base.biz.ai.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.template.ContentTemplateDomain;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateCreateReq;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplatePageQuery;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateRecommendQuery;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateRes;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateStatusReq;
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
 * 内容模板管理入口
 */
@RestController
@RequiredArgsConstructor
@RoleLimit(value = {AccountEnum.Identity.PLATFORM})
@RequestMapping("/ai/prompt-template")
public class ContentTemplateController {

    private final ContentTemplateDomain domain;

    /**
     * 新增提示词或其他内容模板
     *
     * @param req 模板内容
     * @return 新模板主键
     */
    @PostMapping("/save")
    public PlatformResult<Long> save(@Valid @RequestBody ContentTemplateCreateReq req) {
        return PlatformResult.success(domain.save(req));
    }

    /**
     * 分页查询内容模板
     *
     * @param query 筛选与分页条件
     * @return 模板分页
     */
    @PostMapping("/page")
    public PlatformResult<Page<ContentTemplateRes>> page(@Valid @RequestBody ContentTemplatePageQuery query) {
        return PlatformResult.success(domain.page(query));
    }

    /**
     * 启用提示词模板
     *
     * @param req 模板主键
     */
    @PostMapping("/enable")
    public PlatformResult<Void> enable(@Valid @RequestBody ContentTemplateStatusReq req) {
        domain.enable(req);
        return PlatformResult.success();
    }

    /**
     * 停用提示词模板
     *
     * @param req 模板主键
     */
    @PostMapping("/disable")
    public PlatformResult<Void> disable(@Valid @RequestBody ContentTemplateStatusReq req) {
        domain.disable(req);
        return PlatformResult.success();
    }

    /**
     * 逻辑删除提示词模板
     *
     * @param req 模板主键
     */
    @PostMapping("/delete")
    public PlatformResult<Void> delete(@Valid @RequestBody ContentTemplateStatusReq req) {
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
    public PlatformResult<List<ContentTemplateRes>> recommend(@Valid @RequestBody ContentTemplateRecommendQuery query) {
        return PlatformResult.success(domain.recommend(query));
    }
}
