package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.PromptTemplateRepository;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.PromptTemplateDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.PromptTemplateSceneDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.PromptTemplateDO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.PromptTemplateSceneDO;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * AI 提示词模板仓储实现
 *
 * <p>每个方法只命中一次持久化动作, 模板与场景关联的组装由领域服务编排</p>
 */
@Repository
@RequiredArgsConstructor
public class PromptTemplateRepositoryImpl extends RepositorySupport implements PromptTemplateRepository {

    private static final int ENABLED_STATUS = 1;

    private final PromptTemplateDAO dao;
    private final PromptTemplateSceneDAO sceneDAO;

    @Override
    public Long insert(PromptTemplateDTO template) {
        PromptTemplateDO entity = toEntity(template);
        try {
            dao.insert(entity);
        } catch (DuplicateKeyException e) {
            ThrowsException.exception(BaseErrorCode.EXIST_DATA.getCode(), "模板编码或名称已存在");
        }
        template.setId(entity.getId());
        return entity.getId();
    }

    @Override
    public PromptTemplateDTO findById(Long id) {
        return toDTO(dao.selectById(id));
    }

    @Override
    public void update(PromptTemplateDTO template) {
        try {
            ThrowsException.isTrue(dao.updateById(toEntity(template)) == 0,
                    BaseErrorCode.NODATA.getCode(), "提示词模板不存在");
        } catch (DuplicateKeyException e) {
            ThrowsException.exception(BaseErrorCode.EXIST_DATA.getCode(), "模板编码或名称已存在");
        }
    }

    @Override
    public void updateStatus(Long id, CommonEnum.YesOrNo status) {
        PromptTemplateDO entity = new PromptTemplateDO();
        entity.setId(id);
        entity.setStatus(status);
        ThrowsException.isTrue(dao.updateById(entity) == 0, BaseErrorCode.NODATA.getCode(), "提示词模板不存在");
    }

    @Override
    public void deleteById(Long id) {
        ThrowsException.isTrue(dao.deleteById(id) == 0, BaseErrorCode.NODATA.getCode(), "提示词模板不存在");
    }

    @Override
    public Page<PromptTemplateDTO> page(PromptTemplateQuery query) {
        Page<PromptTemplateDO> page = dao.selectPage(RepositorySupport.page(query), dao.getLw(query));
        return TransferUtils.transferPage(page, PromptTemplateDTO.class);
    }

    @Override
    public List<Long> findTemplateIdsBySceneCode(String sceneCode) {
        return sceneDAO.selectList(new BaseLambdaQueryWrapper<PromptTemplateSceneDO>()
                        .eq(PromptTemplateSceneDO::getSceneCode, sceneCode))
                .stream().map(PromptTemplateSceneDO::getTemplateId).distinct().toList();
    }

    @Override
    public List<PromptTemplateDTO> findByTypeAndIds(String type, Collection<Long> ids,
                                                    AiEnum.PromptCategory category) {
        if (ids.isEmpty()) {
            return List.of();
        }
        BaseLambdaQueryWrapper<PromptTemplateDO> wrapper = new BaseLambdaQueryWrapper<>(PromptTemplateDO.class);
        wrapper.notEmptyEq(PromptTemplateDO::getCategory, category)
                .eq(PromptTemplateDO::getType, type)
                .in(PromptTemplateDO::getId, ids)
                .eq(PromptTemplateDO::getStatus, ENABLED_STATUS)
                .orderByAsc(PromptTemplateDO::getSort, PromptTemplateDO::getId);
        return dao.selectList(wrapper).stream().map(PromptTemplateRepositoryImpl::toDTO).toList();
    }

    @Override
    public Map<Long, List<String>> findSceneCodesByTemplateIds(Collection<Long> templateIds) {
        if (templateIds.isEmpty()) {
            return Map.of();
        }
        return sceneDAO.selectList(new BaseLambdaQueryWrapper<PromptTemplateSceneDO>()
                        .in(PromptTemplateSceneDO::getTemplateId, templateIds)
                        .orderByAsc(PromptTemplateSceneDO::getId))
                .stream()
                .collect(Collectors.groupingBy(PromptTemplateSceneDO::getTemplateId,
                        LinkedHashMap::new,
                        Collectors.mapping(PromptTemplateSceneDO::getSceneCode, Collectors.toList())));
    }

    @Override
    public void deleteScenesByTemplateId(Long templateId) {
        physicalDeleteQWrap(new BaseLambdaQueryWrapper<PromptTemplateSceneDO>()
                .eq(PromptTemplateSceneDO::getTemplateId, templateId), PromptTemplateSceneDO.class);
    }

    @Override
    public void insertScene(Long templateId, String sceneCode) {
        PromptTemplateSceneDO relation = new PromptTemplateSceneDO();
        relation.setTemplateId(templateId);
        relation.setSceneCode(sceneCode);
        sceneDAO.insert(relation);
    }

    private static PromptTemplateDO toEntity(PromptTemplateDTO template) {
        return TransferUtils.transfer(template, PromptTemplateDO::new);
    }

    private static PromptTemplateDTO toDTO(PromptTemplateDO entity) {
        return entity == null ? null : TransferUtils.transfer(entity, PromptTemplateDTO.class);
    }
}
