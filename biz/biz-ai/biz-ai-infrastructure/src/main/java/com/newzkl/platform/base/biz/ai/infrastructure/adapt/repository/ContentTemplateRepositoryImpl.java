package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.ContentTemplateRepository;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.ContentTemplateDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.ContentTemplateSceneDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.ContentTemplateDO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.ContentTemplateSceneDO;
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
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * AI 提示词模板仓储实现
 */
@Repository
@RequiredArgsConstructor
public class ContentTemplateRepositoryImpl implements ContentTemplateRepository {

    private static final int ENABLED_STATUS = 1;

    private final ContentTemplateDAO dao;
    private final ContentTemplateSceneDAO sceneDAO;

    @Override
    @Transactional
    public Long save(ContentTemplateDTO template) {
        ContentTemplateDO entity = toEntity(template);
        try {
            dao.insert(entity);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(BaseErrorCode.EXIST_DATA, "模板编码或名称已存在");
        }
        template.setId(entity.getId());
        replaceScenes(template);
        return entity.getId();
    }

    @Override
    @Transactional
    public void replaceScenes(ContentTemplateDTO template) {
        sceneDAO.delete(new BaseLambdaQueryWrapper<ContentTemplateSceneDO>()
                .eq(ContentTemplateSceneDO::getTemplateId, template.getId()));
        if (template.getSceneCodes() == null) {
            return;
        }
        for (String sceneCode : template.getSceneCodes().stream().distinct().toList()) {
            ContentTemplateSceneDO relation = new ContentTemplateSceneDO();
            relation.setTemplateId(template.getId());
            relation.setSceneCode(sceneCode);
            sceneDAO.insert(relation);
        }
    }

    @Override
    public Page<ContentTemplateDTO> page(ContentTemplatePageQuery query) {
        // 链式经过 MP 的 eq 后会退化为 LambdaQueryWrapper, 用其接收以兼容后续 in 条件
        LambdaQueryWrapper<ContentTemplateDO> wrapper = new BaseLambdaQueryWrapper<ContentTemplateDO>()
                .notEmptyEq(ContentTemplateDO::getType, query.getType())
                .notEmptyLike(ContentTemplateDO::getName, query.getName())
                .eq(query.getStatus() != null, ContentTemplateDO::getStatus, query.getStatus())
                .orderByAsc(ContentTemplateDO::getSort, ContentTemplateDO::getId);
        if (query.getSceneCode() != null && !query.getSceneCode().isBlank()) {
            List<Long> ids = sceneDAO.selectList(new BaseLambdaQueryWrapper<ContentTemplateSceneDO>()
                            .eq(ContentTemplateSceneDO::getSceneCode, query.getSceneCode()))
                    .stream().map(ContentTemplateSceneDO::getTemplateId).distinct().toList();
            wrapper.in(ContentTemplateDO::getId, ids.isEmpty() ? List.of(-1L) : ids);
        }
        Page<ContentTemplateDO> page = dao.selectPage(RepositorySupport.page(query), wrapper);
        Page<ContentTemplateDTO> result = TransferUtils.transferPage(page, ContentTemplateDTO.class);
        result.getRecords().forEach(this::fillScenes);
        return result;
    }

    @Override
    public List<ContentTemplateDTO> findRecommendations(String type, String sceneCode) {
        List<Long> ids = sceneDAO.selectList(new BaseLambdaQueryWrapper<ContentTemplateSceneDO>()
                        .eq(ContentTemplateSceneDO::getSceneCode, sceneCode))
                .stream().map(ContentTemplateSceneDO::getTemplateId).distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        return dao.selectList(new BaseLambdaQueryWrapper<ContentTemplateDO>()
                        .eq(ContentTemplateDO::getType, type)
                        .in(ContentTemplateDO::getId, ids)
                        .eq(ContentTemplateDO::getStatus, ENABLED_STATUS)
                        .orderByAsc(ContentTemplateDO::getSort, ContentTemplateDO::getId))
                .stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional
    public void update(ContentTemplateDTO template) {
        ContentTemplateDO current = dao.selectById(template.getId());
        if (current == null) {
            throw new BusinessException(BaseErrorCode.NODATA, "提示词模板不存在");
        }
        if (!current.getTemplateCode().equals(template.getTemplateCode())) {
            throw new BusinessException(BaseErrorCode.PARAM, "模板编码不可修改");
        }
        try {
            if (dao.updateById(toEntity(template)) == 0) {
                throw new BusinessException(BaseErrorCode.NODATA, "提示词模板不存在");
            }
        } catch (DuplicateKeyException e) {
            throw new BusinessException(BaseErrorCode.EXIST_DATA, "模板编码或名称已存在");
        }
        replaceScenes(template);
    }

    @Override
    public void updateStatus(Long id, int status) {
        ContentTemplateDO entity = new ContentTemplateDO();
        entity.setId(id);
        entity.setStatus(status);
        if (dao.updateById(entity) == 0) {
            throw new BusinessException(BaseErrorCode.NODATA, "提示词模板不存在");
        }
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (dao.deleteById(id) == 0) {
            throw new BusinessException(BaseErrorCode.NODATA, "提示词模板不存在");
        }
        sceneDAO.delete(new BaseLambdaQueryWrapper<ContentTemplateSceneDO>()
                .eq(ContentTemplateSceneDO::getTemplateId, id));
    }

    private void fillScenes(ContentTemplateDTO template) {
        template.setSceneCodes(sceneDAO.selectList(new BaseLambdaQueryWrapper<ContentTemplateSceneDO>()
                        .eq(ContentTemplateSceneDO::getTemplateId, template.getId())
                        .orderByAsc(ContentTemplateSceneDO::getId))
                .stream().map(ContentTemplateSceneDO::getSceneCode).toList());
    }

    private ContentTemplateDO toEntity(ContentTemplateDTO template) {
        return TransferUtils.transfer(template, ContentTemplateDO::new);
    }

    private ContentTemplateDTO toDTO(ContentTemplateDO entity) {
        ContentTemplateDTO template = TransferUtils.transfer(entity, ContentTemplateDTO.class);
        fillScenes(template);
        return template;
    }
}
