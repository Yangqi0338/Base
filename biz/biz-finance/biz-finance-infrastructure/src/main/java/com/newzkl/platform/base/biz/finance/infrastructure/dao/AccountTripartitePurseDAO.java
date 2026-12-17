package com.newzkl.platform.base.biz.finance.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountTripartitePurseDO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountTripartitePurseQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * AccountTripartitePurseDAO
 *
 * <p>汇付开户记录纯 insert 落库; 绑定银行卡记录支持查询与默认标记维护</p>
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
                .notEmptyEq(AccountTripartitePurseDO::getDataType, query.getDataType())
                .notEmptyEq(AccountTripartitePurseDO::getBankNo, query.getBankNo())
                ;
        wrapper.orderBy(query);
        return wrapper;
    }
}
