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
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<PromptTemplateSceneDO> getLw(PromptTemplateSceneQuery query) {
        BaseLambdaQueryWrapper<PromptTemplateSceneDO> wrapper = new BaseLambdaQueryWrapper<>(PromptTemplateSceneDO.class);
        wrapper.notEmptyEq(PromptTemplateSceneDO::getTemplateId, query.getTemplateId());
        wrapper.notEmptyEq(PromptTemplateSceneDO::getSceneCode, query.getSceneCode());
        wrapper.orderBy(query);
        return wrapper;
    }
}
