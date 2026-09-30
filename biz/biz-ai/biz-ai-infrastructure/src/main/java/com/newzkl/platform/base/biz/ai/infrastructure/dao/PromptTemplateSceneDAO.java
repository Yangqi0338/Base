package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.PromptTemplateSceneDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 提示词模板场景关联数据访问
 */
@Mapper
public interface PromptTemplateSceneDAO extends BaseMapper<PromptTemplateSceneDO> {
}
