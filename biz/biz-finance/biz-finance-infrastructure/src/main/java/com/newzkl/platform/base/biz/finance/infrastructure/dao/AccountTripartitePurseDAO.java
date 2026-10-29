package com.newzkl.platform.base.biz.finance.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountTripartitePurseDO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountTripartitePurseQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * AccountTripartitePurseDAO
 *
 * <p>只增不查不维护: 仅依赖 {@link BaseMapper#insert} 落库。</p>
 */
@Mapper
public interface AccountTripartitePurseDAO extends BaseMapper<AccountTripartitePurseDO> {

    /**
     * 构建三方账户分页查询条件
     *
     * @param query 查询条件
     * @return 查询包装器
     */
    default BaseLambdaQueryWrapper<AccountTripartitePurseDO> getLw(AccountTripartitePurseQuery query) {
        BaseLambdaQueryWrapper<AccountTripartitePurseDO> wrapper = new BaseLambdaQueryWrapper<AccountTripartitePurseDO>()
                .notEmptyEq(AccountTripartitePurseDO::getAccountType, query.getAccountType())
                .notEmptyEq(AccountTripartitePurseDO::getAccountId, query.getAccountId())
                ;
        wrapper.orderBy(query);
        return wrapper;
    }
}
