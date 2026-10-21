package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiModelRepository;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.AiModelDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.AiModelSceneDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiModelDO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiModelSceneDO;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.model.AiModelDTO;
import com.newzkl.platform.base.biz.ai.model.model.AiModelPageQuery;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * AI 模型及场景配置仓储实现
 */
@Repository
@RequiredArgsConstructor
public class AiModelRepositoryImpl extends RepositorySupport implements AiModelRepository {

    private static final int RUNNING = 1;
    private static final int ENABLED = 1;

    private final AiModelDAO modelDAO;
    private final AiModelSceneDAO sceneDAO;

    @Override
    public Page<AiModelDTO> page(AiModelPageQuery query) {
        // 分页默认按主键倒序, 原 getLw 内固定排序改由查询对象标记表达
        query.setOrderByIdDesc(true);
        Page<AiModelDO> page = modelDAO.selectPage(RepositorySupport.page(query), modelDAO.getLw(query));
        Page<AiModelDTO> result = TransferUtils.transferPage(page, AiModelDTO.class);
        result.getRecords().forEach(this::fillScenes);
        return result;
    }

    @Override
    public Optional<AiModelDTO> findById(Long id) {
        AiModelDO entity = modelDAO.selectById(id);
        if (entity == null) {
            return Optional.empty();
        }
        AiModelDTO dto = toDTO(entity);
        fillScenes(dto);
        return Optional.of(dto);
    }

    @Override
    public Optional<AiModelDTO> findByCode(String modelCode) {
        AiModelPageQuery query = new AiModelPageQuery();
        query.setModelCode(modelCode);
        AiModelDO entity = getOne(modelDAO, modelDAO.getLw(query));
        if (entity == null) {
            return Optional.empty();
        }
        AiModelDTO dto = toDTO(entity);
        fillScenes(dto);
        return Optional.of(dto);
    }

    @Override
    public Optional<AiModelSceneDTO> findEnabledScene(Long modelId, AiEnum.ModelSceneCode sceneCode) {
        AiModelDO model = modelDAO.selectById(modelId);
        if (model == null || !AiEnum.ModelType.valueOf(model.getModelType()).equals(sceneCode.getModelType())
                || model.getStatus() != RUNNING) {
            return Optional.empty();
        }
        AiModelSceneQuery query = new AiModelSceneQuery();
        query.setModelId(modelId);
        query.setSceneCode(sceneCode.name());
        query.setEnabled(ENABLED);
        AiModelSceneDO entity = getOne(sceneDAO, sceneDAO.getLw(query));
        return Optional.ofNullable(toSceneDTO(entity));
    }

    @Override
    public Page<AiModelDTO> findRunningByType(AiEnum.ModelType type) {
        AiModelPageQuery query = new AiModelPageQuery();
        query.setPageNo(1);
        query.setPageSize(100);
        query.setModelType(type);
        return page(query);
    }

    @Override
    public int countRunningByType(AiEnum.ModelType type) {
        BaseLambdaQueryWrapper<AiModelDO> wrapper = new BaseLambdaQueryWrapper<>(AiModelDO.class);
        wrapper.eq(AiModelDO::getModelType, type.name());
        wrapper.eq(AiModelDO::getStatus, RUNNING);
        return Math.toIntExact(modelDAO.selectCount(wrapper));
    }

    @Override
    public List<AiModelDTO> listByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        AiModelPageQuery query = new AiModelPageQuery();
        query.setIdList(new ArrayList<>(ids));
        return modelDAO.selectList(modelDAO.getLw(query)).stream()
                .map(this::toDTO)
                .toList();
    }

    @Override
    public Long save(AiModelDTO model) {
        AiModelDO entity = TransferUtils.transfer(model, AiModelDO::new);
        entity.setModelType(model.getModelType().name());
        entity.setStatus(RUNNING);
        if (entity.getId() == null) {
            modelDAO.insert(entity);
        } else {
            modelDAO.updateById(entity);
        }
        if (model.getScenes() != null) {
            for (AiModelSceneDTO scene : model.getScenes()) {
                AiModelSceneDO sceneEntity = toSceneDO(scene);
                sceneEntity.setModelId(entity.getId());
                AiModelSceneQuery sceneQuery = new AiModelSceneQuery();
                sceneQuery.setModelId(entity.getId());
                sceneQuery.setSceneCode(scene.getSceneCode());
                AiModelSceneDO existing = getOne(sceneDAO, sceneDAO.getLw(sceneQuery));
                if (existing == null) {
                    sceneDAO.insert(sceneEntity);
                } else {
                    sceneEntity.setId(existing.getId());
                    sceneDAO.updateById(sceneEntity);
                }
            }
        }
        return entity.getId();
    }

    private void fillScenes(AiModelDTO model) {
        AiModelSceneQuery query = new AiModelSceneQuery();
        query.setModelId(model.getId());
        query.setOrderByIdAsc(true);
        List<AiModelSceneDO> scenes = sceneDAO.selectList(sceneDAO.getLw(query));
        model.setScenes(scenes.stream().map(this::toSceneDTO).toList());
    }

    private AiModelDTO toDTO(AiModelDO entity) {
        AiModelDTO dto = TransferUtils.transfer(entity, AiModelDTO.class);
        dto.setModelType(AiEnum.ModelType.valueOf(entity.getModelType()));
        return dto;
    }

    private AiModelSceneDTO toSceneDTO(AiModelSceneDO entity) {
        if (entity == null) {
            return null;
        }
        return AiModelSceneDTO.builder()
                .id(entity.getId()).modelId(entity.getModelId()).sceneCode(entity.getSceneCode())
                .sceneName(entity.getSceneName()).enabled(entity.getEnabled())
                .inputImageCount(entity.getInputImageCount()).inputImageSizeMaxKb(entity.getInputImageSizeMaxKb())
                .inputImageWidthMin(entity.getInputImageWidthMin())
                .inputImageWidthMax(entity.getInputImageWidthMax())
                .inputImageHeightMin(entity.getInputImageHeightMin())
                .inputImageHeightMax(entity.getInputImageHeightMax())
                .inputImageRatioMax(entity.getInputImageRatioMax())
                .supportedFormats(parseList(entity.getSupportedFormats())).descriptionLimit(entity.getDescriptionLimit())
                .scenePrompt(entity.getScenePrompt())
                .ratios(parseList(entity.getRatios())).resolutions(parseList(entity.getResolutions()))
                .outputCountLimit(entity.getOutputCountLimit())
                .outputCountMin(entity.getOutputCountMin())
                .outputWidthMin(entity.getOutputWidthMin())
                .outputWidthMax(entity.getOutputWidthMax())
                .outputHeightMin(entity.getOutputHeightMin())
                .outputHeightMax(entity.getOutputHeightMax())
                .outputRatioMax(entity.getOutputRatioMax())
                .ext(entity.getExt()).build();
    }

    private AiModelSceneDO toSceneDO(AiModelSceneDTO dto) {
        AiModelSceneDO entity = new AiModelSceneDO();
        entity.setId(dto.getId());
        entity.setSceneCode(dto.getSceneCode());
        entity.setSceneName(dto.getSceneName());
        entity.setEnabled(dto.getEnabled());
        entity.setInputImageCount(dto.getInputImageCount());
        entity.setInputImageSizeMaxKb(dto.getInputImageSizeMaxKb());
        entity.setInputImageWidthMin(dto.getInputImageWidthMin());
        entity.setInputImageWidthMax(dto.getInputImageWidthMax());
        entity.setInputImageHeightMin(dto.getInputImageHeightMin());
        entity.setInputImageHeightMax(dto.getInputImageHeightMax());
        entity.setInputImageRatioMax(dto.getInputImageRatioMax());
        entity.setSupportedFormats(JSONUtil.toJsonStr(dto.getSupportedFormats()));
        entity.setDescriptionLimit(dto.getDescriptionLimit());
        entity.setScenePrompt(dto.getScenePrompt());
        entity.setRatios(JSONUtil.toJsonStr(dto.getRatios()));
        entity.setResolutions(JSONUtil.toJsonStr(dto.getResolutions()));
        entity.setOutputCountLimit(dto.getOutputCountLimit());
        entity.setOutputCountMin(dto.getOutputCountMin());
        entity.setOutputWidthMin(dto.getOutputWidthMin());
        entity.setOutputWidthMax(dto.getOutputWidthMax());
        entity.setOutputHeightMin(dto.getOutputHeightMin());
        entity.setOutputHeightMax(dto.getOutputHeightMax());
        entity.setOutputRatioMax(dto.getOutputRatioMax());
        entity.setExt(dto.getExt());
        return entity;
    }

    private List<String> parseList(String value) {
        return value == null ? List.of() : JSONUtil.toList(value, String.class);
    }
}
