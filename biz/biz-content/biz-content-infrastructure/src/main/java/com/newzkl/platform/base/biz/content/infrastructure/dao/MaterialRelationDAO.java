package com.newzkl.platform.base.biz.content.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.content.infrastructure.entity.MaterialRelationDO;
import com.newzkl.platform.base.biz.content.model.material.MaterialRelationType;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 素材关联 DAO
 *
 * @author KC
 */
@Mapper
public interface MaterialRelationDAO extends BaseMapper<MaterialRelationDO> {

    /**
     * 构建按业务对象查询的关联条件 (顺序升序)
     *
     * @param type  业务类型
     * @param bizId 业务主键
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<MaterialRelationDO> getLwByBiz(MaterialRelationType type, Long bizId) {
        BaseLambdaQueryWrapper<MaterialRelationDO> wrapper = new BaseLambdaQueryWrapper<>(MaterialRelationDO.class);
        wrapper.notNullEq(MaterialRelationDO::getType, type);
        wrapper.notNullEq(MaterialRelationDO::getBizId, bizId);
        wrapper.orderByAsc(MaterialRelationDO::getSort);
        return wrapper;
    }

    /**
     * 构建按素材批量查询的关联条件
     *
     * @param type       业务类型
     * @param materialIds 素材主键列表
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<MaterialRelationDO> getLwByMaterialIds(MaterialRelationType type,
                                                                         List<Long> materialIds) {
        BaseLambdaQueryWrapper<MaterialRelationDO> wrapper = new BaseLambdaQueryWrapper<>(MaterialRelationDO.class);
        wrapper.notNullEq(MaterialRelationDO::getType, type);
        wrapper.notEmptyIn(MaterialRelationDO::getMaterialId, materialIds);
        return wrapper;
    }

    /**
     * 构建按业务对象批量查询的关联条件
     *
     * @param type    业务类型
     * @param bizIds  业务主键列表
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<MaterialRelationDO> getLwByBizIds(MaterialRelationType type, List<Long> bizIds) {
        BaseLambdaQueryWrapper<MaterialRelationDO> wrapper = new BaseLambdaQueryWrapper<>(MaterialRelationDO.class);
        wrapper.notNullEq(MaterialRelationDO::getType, type);
        wrapper.notEmptyIn(MaterialRelationDO::getBizId, bizIds);
        return wrapper;
    }

    /**
     * 构建按素材查询的关联条件 (不限业务类型)
     *
     * @param materialId 素材主键
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<MaterialRelationDO> getLwByMaterialId(Long materialId) {
        return new BaseLambdaQueryWrapper<MaterialRelationDO>()
                .notNullEq(MaterialRelationDO::getMaterialId, materialId);
    }
}
