package com.newzkl.platform.base.biz.ai.domain.template;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.ContentTemplateRepository;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateCreateReq;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplatePageQuery;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 平台内容模板管理
 */
@Service
@RequiredArgsConstructor
public class ContentTemplateDomain {

    private final ContentTemplateRepository repository;

    /**
     * 新增内容模板
     *
     * @param req 模板内容
     * @return 模板主键
     */
    public Long create(ContentTemplateCreateReq req) {
        String category = req.category() == null || req.category().isBlank() ? "GENERAL" : req.category();
        ContentTemplateDTO template = ContentTemplateDTO.builder()
                .templateCode(req.templateCode())
                .type(req.type())
                .category(category)
                .name(req.name())
                .content(req.content())
                .status(0)
                .sort(req.sort() == null ? 0 : req.sort())
                .remark(req.remark())
                .version(1)
                .build();
        return repository.save(template);
    }

    /**
     * 分页查询内容模板
     *
     * @param query 查询条件
     * @return 模板分页
     */
    public Page<ContentTemplateRes> page(ContentTemplatePageQuery query) {
        return TransferUtils.transferPage(repository.page(query), ContentTemplateRes.class);
    }
}
