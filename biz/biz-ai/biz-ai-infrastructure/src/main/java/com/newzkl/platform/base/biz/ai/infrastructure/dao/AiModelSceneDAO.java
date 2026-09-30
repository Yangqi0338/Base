package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiModelSceneDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 模型场景数据库访问接口
 */
@Mapper
public interface AiModelSceneDAO extends BaseMapper<AiModelSceneDO> {
}
