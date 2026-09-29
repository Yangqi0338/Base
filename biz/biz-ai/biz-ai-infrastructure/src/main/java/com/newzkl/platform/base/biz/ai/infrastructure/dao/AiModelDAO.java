package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiModelDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 模型主数据数据库访问接口
 */
@Mapper
public interface AiModelDAO extends BaseMapper<AiModelDO> {
}
