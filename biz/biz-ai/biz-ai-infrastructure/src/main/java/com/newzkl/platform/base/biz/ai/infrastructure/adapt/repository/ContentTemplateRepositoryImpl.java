package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.ContentTemplateRepository;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.ContentTemplateDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.ContentTemplateDO;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplatePageQuery;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

/**
 * 内容模板仓储实现
 */
@Repository
@RequiredArgsConstructor
public class ContentTemplateRepositoryImpl implements ContentTemplateRepository {

    private final ContentTemplateDAO dao;

    @Override
    public Long save(ContentTemplateDTO template) {
        ContentTemplateDO entity = TransferUtils.transfer(template, ContentTemplateDO::new);
        try {
            dao.insert(entity);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(BaseErrorCode.EXIST_DATA, "模板编码或同类型同场景名称已存在");
        }
        return entity.getId();
    }

    @Override
    public Page<ContentTemplateDTO> page(ContentTemplatePageQuery query) {
        Page<ContentTemplateDO> page = dao.selectPage(RepositorySupport.page(query),
                new BaseLambdaQueryWrapper<ContentTemplateDO>()
                        .notEmptyEq(ContentTemplateDO::getType, query.getType())
                        .notEmptyEq(ContentTemplateDO::getCategory, query.getCategory())
                        .notEmptyLike(ContentTemplateDO::getName, query.getName())
                        .eq(query.getStatus() != null, ContentTemplateDO::getStatus, query.getStatus())
                        .orderByAsc(ContentTemplateDO::getSort, ContentTemplateDO::getId));
        return TransferUtils.transferPage(page, ContentTemplateDTO.class);
    }
}
