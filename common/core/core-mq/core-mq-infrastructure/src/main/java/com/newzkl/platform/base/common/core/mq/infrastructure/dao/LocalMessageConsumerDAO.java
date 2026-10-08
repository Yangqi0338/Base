package com.newzkl.platform.base.common.core.mq.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.common.core.mq.infrastructure.entity.LocalMessageConsumerDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 本地消息消费组记录 DAO
 */
@Mapper
public interface LocalMessageConsumerDAO extends BaseMapper<LocalMessageConsumerDO> {
}
