package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiCallLogDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 调用日志 DAO
 *
 * @author KC
 */
@Mapper
public interface AiCallLogDAO extends BaseMapper<AiCallLogDO> {
}