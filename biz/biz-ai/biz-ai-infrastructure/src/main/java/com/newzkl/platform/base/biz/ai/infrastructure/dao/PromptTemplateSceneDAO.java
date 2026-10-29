package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.PromptTemplateSceneDO;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateSceneQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 提示词模板场景关联数据访问
 */
@Mapper
public interface PromptTemplateSceneDAO extends BaseMapper<PromptTemplateSceneDO> {

    /**
     * 构建模板场景关联查询条件
     *
     * <p>原 {@code getLwBySceneCode}、{@code getLwByTemplateId} 与
     * {@code getLwByTemplateIdOrderById} 的条件已并入 {@link PromptTemplateSceneQuery}:
     * 模板主键、场景编码为空时不追加条件; 主键升序由
     * {@link PromptTemplateSceneQuery#getOrderByIdAsc()} 显式开启,
     * 关联删除与按模板查询维持原无排序语义。</p>
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<PromptTemplateSceneDO> getLw(PromptTemplateSceneQuery query) {
        BaseLambdaQueryWrapper<PromptTemplateSceneDO> wrapper = new BaseLambdaQueryWrapper<>(PromptTemplateSceneDO.class);
        wrapper.notEmptyEq(PromptTemplateSceneDO::getTemplateId, query.getTemplateId());
        wrapper.notEmptyEq(PromptTemplateSceneDO::getSceneCode, query.getSceneCode());
        if (Boolean.TRUE.equals(query.getOrderByIdAsc())) {
            wrapper.orderByAsc(PromptTemplateSceneDO::getId);
        }
        wrapper.orderBy(query);
        return wrapper;
    }
}
