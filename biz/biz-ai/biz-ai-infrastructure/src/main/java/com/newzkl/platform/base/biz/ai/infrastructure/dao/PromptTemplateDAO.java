package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.PromptTemplateDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 提示词模板数据库访问接口
 */
@Mapper
public interface PromptTemplateDAO extends BaseMapper<PromptTemplateDO> {
}
