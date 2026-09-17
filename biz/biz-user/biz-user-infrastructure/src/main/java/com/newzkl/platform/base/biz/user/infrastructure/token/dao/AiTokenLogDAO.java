package com.newzkl.platform.base.biz.user.infrastructure.token.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.user.infrastructure.token.entity.AiTokenLogDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI Token 消耗日志 DAO
 *
 * @author KC
 */
@Mapper
public interface AiTokenLogDAO extends BaseMapper<AiTokenLogDO> {
}
