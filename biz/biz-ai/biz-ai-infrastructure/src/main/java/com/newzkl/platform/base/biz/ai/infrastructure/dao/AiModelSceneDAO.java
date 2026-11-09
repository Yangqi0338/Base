package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiModelSceneDO;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 模型场景数据库访问接口
 */
@Mapper
public interface AiModelSceneDAO extends BaseMapper<AiModelSceneDO> {

    /**
     * 构建模型场景查询条件
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<AiModelSceneDO> getLw(AiModelSceneQuery query) {
        BaseLambdaQueryWrapper<AiModelSceneDO> wrapper = new BaseLambdaQueryWrapper<>(AiModelSceneDO.class);
        wrapper.eq(AiModelSceneDO::getModelId, query.getModelId());
        wrapper.notEmptyEq(AiModelSceneDO::getSceneCode, query.getSceneCode());
        wrapper.notNullEq(AiModelSceneDO::getEnabled, query.getEnabled());
        wrapper.orderBy(query);
        return wrapper;
    }
}
