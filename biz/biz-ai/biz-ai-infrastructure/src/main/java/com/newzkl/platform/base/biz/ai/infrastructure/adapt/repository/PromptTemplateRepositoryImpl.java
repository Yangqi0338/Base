package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.PromptTemplateRepository;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.PromptTemplateDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.PromptTemplateSceneDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.PromptTemplateDO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.PromptTemplateSceneDO;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplatePageQuery;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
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
public class PromptTemplateRepositoryImpl extends RepositorySupport implements PromptTemplateRepository {

    private static final int ENABLED_STATUS = 1;

    private final PromptTemplateDAO dao;
    private final PromptTemplateSceneDAO sceneDAO;

    @Override
    @Transactional
    public Long save(PromptTemplateDTO template) {
        PromptTemplateDO entity = toEntity(template);
        try {
            dao.insert(entity);
        } catch (DuplicateKeyException e) {
            throw new PlatformException(BaseErrorCode.EXIST_DATA.getCode(), "模板编码或名称已存在");
        }
        template.setId(entity.getId());
        replaceScenes(template);
        return entity.getId();
    }

    @Override
    @Transactional
    public void replaceScenes(PromptTemplateDTO template) {
        physicalDeleteQWrap(new BaseLambdaQueryWrapper<PromptTemplateSceneDO>()
                .eq(PromptTemplateSceneDO::getTemplateId, template.getId()), PromptTemplateSceneDO.class);
        if (template.getSceneCodes() == null) {
            return;
        }
        for (String sceneCode : template.getSceneCodes().stream().distinct().toList()) {
            PromptTemplateSceneDO relation = new PromptTemplateSceneDO();
            relation.setTemplateId(template.getId());
            relation.setSceneCode(sceneCode);
            sceneDAO.insert(relation);
        }
    }

    @Override
    public Page<PromptTemplateDTO> page(PromptTemplatePageQuery query) {
        // 链式经过 MP 的 eq 后会退化为 LambdaQueryWrapper, 用其接收以兼容后续 in 条件
        LambdaQueryWrapper<PromptTemplateDO> wrapper = new BaseLambdaQueryWrapper<PromptTemplateDO>()
                .notEmptyEq(PromptTemplateDO::getType, query.getType())
                .notEmptyLike(PromptTemplateDO::getName, query.getName())
                .eq(query.getStatus() != null, PromptTemplateDO::getStatus, query.getStatus())
                .orderByAsc(PromptTemplateDO::getSort, PromptTemplateDO::getId);
        if (query.getSceneCode() != null && !query.getSceneCode().isBlank()) {
            List<Long> ids = sceneDAO.selectList(new BaseLambdaQueryWrapper<PromptTemplateSceneDO>()
                            .eq(PromptTemplateSceneDO::getSceneCode, query.getSceneCode()))
                    .stream().map(PromptTemplateSceneDO::getTemplateId).distinct().toList();
            wrapper.in(PromptTemplateDO::getId, ids.isEmpty() ? List.of(-1L) : ids);
        }
        Page<PromptTemplateDO> page = dao.selectPage(RepositorySupport.page(query), wrapper);
        Page<PromptTemplateDTO> result = TransferUtils.transferPage(page, PromptTemplateDTO.class);
        result.getRecords().forEach(this::fillScenes);
        return result;
    }

    @Override
    public List<PromptTemplateDTO> findRecommendations(String type, String sceneCode) {
        List<Long> ids = sceneDAO.selectList(new BaseLambdaQueryWrapper<PromptTemplateSceneDO>()
                        .eq(PromptTemplateSceneDO::getSceneCode, sceneCode))
                .stream().map(PromptTemplateSceneDO::getTemplateId).distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        return dao.selectList(new BaseLambdaQueryWrapper<PromptTemplateDO>()
                        .eq(PromptTemplateDO::getType, type)
                        .in(PromptTemplateDO::getId, ids)
                        .eq(PromptTemplateDO::getStatus, ENABLED_STATUS)
                        .orderByAsc(PromptTemplateDO::getSort, PromptTemplateDO::getId))
                .stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional
    public void update(PromptTemplateDTO template) {
        PromptTemplateDO current = dao.selectById(template.getId());
        if (current == null) {
            throw new PlatformException(BaseErrorCode.NODATA.getCode(), "提示词模板不存在");
        }
        if (!current.getTemplateCode().equals(template.getTemplateCode())) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "模板编码不可修改");
        }
        try {
            PromptTemplateDO entity = toEntity(template);
            entity.setVersion(current.getVersion() == null ? 1 : current.getVersion() + 1);
            if (dao.updateById(entity) == 0) {
                throw new PlatformException(BaseErrorCode.NODATA.getCode(), "提示词模板不存在");
            }
        } catch (DuplicateKeyException e) {
            throw new PlatformException(BaseErrorCode.EXIST_DATA.getCode(), "模板编码或名称已存在");
        }
        replaceScenes(template);
    }

    @Override
    public void updateStatus(Long id, int status) {
        PromptTemplateDO entity = new PromptTemplateDO();
        entity.setId(id);
        entity.setStatus(status);
        if (dao.updateById(entity) == 0) {
            throw new PlatformException(BaseErrorCode.NODATA.getCode(), "提示词模板不存在");
        }
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (dao.deleteById(id) == 0) {
            throw new PlatformException(BaseErrorCode.NODATA.getCode(), "提示词模板不存在");
        }
        physicalDeleteQWrap(new BaseLambdaQueryWrapper<PromptTemplateSceneDO>()
                .eq(PromptTemplateSceneDO::getTemplateId, id), PromptTemplateSceneDO.class);
    }

    private void fillScenes(PromptTemplateDTO template) {
        template.setSceneCodes(sceneDAO.selectList(new BaseLambdaQueryWrapper<PromptTemplateSceneDO>()
                        .eq(PromptTemplateSceneDO::getTemplateId, template.getId())
                        .orderByAsc(PromptTemplateSceneDO::getId))
                .stream().map(PromptTemplateSceneDO::getSceneCode).toList());
    }

    private PromptTemplateDO toEntity(PromptTemplateDTO template) {
        return TransferUtils.transfer(template, PromptTemplateDO::new);
    }

    private PromptTemplateDTO toDTO(PromptTemplateDO entity) {
        PromptTemplateDTO template = TransferUtils.transfer(entity, PromptTemplateDTO.class);
        fillScenes(template);
        return template;
    }
}
