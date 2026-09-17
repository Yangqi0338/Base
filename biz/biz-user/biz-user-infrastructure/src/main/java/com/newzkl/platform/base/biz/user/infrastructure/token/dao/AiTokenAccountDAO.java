package com.newzkl.platform.base.biz.user.infrastructure.token.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.user.infrastructure.token.entity.AiTokenAccountDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI Token 账户 DAO
 *
 * @author KC
 */
@Mapper
public interface AiTokenAccountDAO extends BaseMapper<AiTokenAccountDO> {
}
