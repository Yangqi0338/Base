package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiModelDO;
import com.newzkl.platform.base.biz.ai.model.model.AiModelPageQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 模型主数据数据库访问接口
 */
@Mapper
public interface AiModelDAO extends BaseMapper<AiModelDO> {

    /**
     * 构建模型查询条件
     *
     * <p>原 {@code getLwByModelCode} 与 {@code getLwByIds} 的入参已并入
     * {@link AiModelPageQuery#getModelCode()} / {@link AiModelPageQuery#getIdList()}:
     * 两者为空时不追加条件; 分页默认排序由 {@link AiModelPageQuery#getOrderByIdDesc()} 显式开启,
     * 编码/主键集合查询维持原无排序语义。</p>
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<AiModelDO> getLw(AiModelPageQuery query) {
        BaseLambdaQueryWrapper<AiModelDO> wrapper = new BaseLambdaQueryWrapper<>(AiModelDO.class);
        wrapper.eq(query.getModelType() != null, AiModelDO::getModelType,
                query.getModelType() == null ? null : query.getModelType().name());
        wrapper.notEmptyEq(AiModelDO::getModelCode, query.getModelCode());
        wrapper.notEmptyIn(AiModelDO::getId, query.getIdList());
        if (Boolean.TRUE.equals(query.getOrderByIdDesc())) {
            wrapper.orderByDesc(AiModelDO::getId);
        }
        wrapper.orderBy(query);
        return wrapper;
    }
}
