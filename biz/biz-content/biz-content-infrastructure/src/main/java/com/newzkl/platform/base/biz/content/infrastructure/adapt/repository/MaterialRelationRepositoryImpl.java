package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.infrastructure.dao.MaterialRelationDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.MaterialRelationDO;
import com.newzkl.platform.base.biz.content.model.material.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.material.MaterialBizType;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 素材关联仓储实现
 *
 * <p>类型与素材关联的码值转换只在本类收敛</p>
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class MaterialRelationRepositoryImpl extends RepositorySupport implements MaterialRelationRepository {

    private final MaterialRelationDAO dao;

    @Override
    public List<MaterialRelationDTO> listByBiz(MaterialBizType type, Long bizId) {
        return dao.selectList(dao.getLwByBiz(type, bizId)).stream().map(this::toDTO).toList();
    }

    @Override
    public List<MaterialRelationDTO> listByBizIds(MaterialBizType type, List<Long> bizIds) {
        if (bizIds == null || bizIds.isEmpty()) {
            return List.of();
        }
        return dao.selectList(dao.getLwByBizIds(type, bizIds)).stream().map(this::toDTO).toList();
    }

    @Override
    public List<MaterialRelationDTO> listByMaterialIds(MaterialBizType type, List<Long> materialIds) {
        if (materialIds == null || materialIds.isEmpty()) {
            return List.of();
        }
        return dao.selectList(dao.getLwByMaterialIds(type, materialIds)).stream().map(this::toDTO).toList();
    }

    @Override
    public List<MaterialRelationDTO> listByMaterialId(Long materialId) {
        if (materialId == null) {
            return List.of();
        }
        return dao.selectList(dao.getLwByMaterialId(materialId)).stream().map(this::toDTO).toList();
    }

    @Override
    public int countByMaterialId(Long materialId) {
        if (materialId == null) {
            return 0;
        }
        Long count = dao.selectCount(dao.getLwByMaterialId(materialId));
        return count == null ? 0 : count.intValue();
    }

    @Override
    public int deleteByBiz(MaterialBizType type, Long bizId) {
        return dao.delete(dao.getLwByBiz(type, bizId));
    }

    @Override
    public int deleteByMaterialId(Long materialId) {
        if (materialId == null) {
            return 0;
        }
        return dao.delete(dao.getLwByMaterialId(materialId));
    }

    @Override
    public void insertBatch(List<MaterialRelationDTO> relations) {
        if (relations == null || relations.isEmpty()) {
            return;
        }
        List<MaterialRelationDO> entities = relations.stream().map(this::toEntity).toList();
        entities.forEach(MaterialRelationDO::preInsert);
        dao.insert(entities);
    }

    /**
     * 持久化数据转实体
     *
     * @param relation 素材关联
     * @return 关联实体
     */
    private MaterialRelationDO toEntity(MaterialRelationDTO relation) {
        MaterialRelationDO entity = new MaterialRelationDO();
        entity.setMaterialId(relation.getMaterialId());
        entity.setBizId(relation.getBizId());
        entity.setType(relation.getType());
        entity.setName(relation.getName());
        entity.setUrl(relation.getUrl());
        entity.setSort(relation.getSort());
        entity.setExtra(relation.getExtra());
        return entity;
    }

    /**
     * 实体转持久化数据
     *
     * @param entity 关联实体
     * @return 素材关联
     */
    private MaterialRelationDTO toDTO(MaterialRelationDO entity) {
        MaterialRelationDTO relation = new MaterialRelationDTO();
        relation.setId(entity.getId());
        relation.setMaterialId(entity.getMaterialId());
        relation.setBizId(entity.getBizId());
        relation.setType(entity.getType());
        relation.setName(entity.getName());
        relation.setUrl(entity.getUrl());
        relation.setSort(entity.getSort());
        relation.setExtra(entity.getExtra());
        relation.setCreateTime(entity.getCreateTime());
        return relation;
    }
}
