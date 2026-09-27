package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiTaskDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 生成任务数据库访问接口
 */
@Mapper
public interface AiTaskDAO extends BaseMapper<AiTaskDO> {
}
