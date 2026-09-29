package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiTaskCallLogDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 调用日志数据库访问接口
 */
@Mapper
public interface AiTaskCallLogDAO extends BaseMapper<AiTaskCallLogDO> {
}
