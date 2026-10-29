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
     *
     * <p>原 {@code getLwByModelIdAndSceneCode}、{@code getLwByEnabledScene} 与
     * {@code getLwByModelId} 的条件已并入 {@link AiModelSceneQuery}:
     * 模型 ID 恒按等值匹配; 场景编码、启用状态为空时不追加条件;
     * 主键升序由 {@link AiModelSceneQuery#getOrderByIdAsc()} 显式开启,
     * 编码/启用场景查询维持原无排序语义。</p>
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<AiModelSceneDO> getLw(AiModelSceneQuery query) {
        BaseLambdaQueryWrapper<AiModelSceneDO> wrapper = new BaseLambdaQueryWrapper<>(AiModelSceneDO.class);
        wrapper.eq(AiModelSceneDO::getModelId, query.getModelId());
        wrapper.notEmptyEq(AiModelSceneDO::getSceneCode, query.getSceneCode());
        wrapper.eq(query.getEnabled() != null, AiModelSceneDO::getEnabled, query.getEnabled());
        if (Boolean.TRUE.equals(query.getOrderByIdAsc())) {
            wrapper.orderByAsc(AiModelSceneDO::getId);
        }
        wrapper.orderBy(query);
        return wrapper;
    }
}
