package com.newzkl.platform.base.biz.ai.action.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.template.ContentTemplateDomain;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateCreateReq;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplatePageQuery;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateRes;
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
 * 平台内容模板管理入口
 */
@RestController
@RequiredArgsConstructor
@RoleLimit(value = {AccountEnum.Identity.PLATFORM})
@RequestMapping("/ai/content-template")
public class ContentTemplateController {

    private final ContentTemplateDomain domain;

    /**
     * 新增提示词或其他内容模板
     *
     * @param req 模板内容
     * @return 新模板主键
     */
    @PostMapping("/create")
    public PlatformResult<Long> create(@Valid @RequestBody ContentTemplateCreateReq req) {
        return PlatformResult.success(domain.create(req));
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
}
