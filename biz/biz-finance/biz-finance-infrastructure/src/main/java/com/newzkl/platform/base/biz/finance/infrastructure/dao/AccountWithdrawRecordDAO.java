package com.newzkl.platform.base.biz.finance.infrastructure.dao;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountWithdrawRecordDO;
import com.newzkl.platform.base.biz.finance.model.purse.req.TripartiteWithdrawRecordQuery;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import org.apache.ibatis.annotations.Mapper;

/**
 * AccountWithdrawRecordDAO继承基类
 *
 * @author 86176
 */
@Mapper
public interface AccountWithdrawRecordDAO extends BaseMapper<AccountWithdrawRecordDO> {

    /**
     * 构建提现记录查询条件
     *
     * <p>合并原 {@code getLwByAlterState}: withdrawId 非空时精确匹配主键; state 非空且非 SUCCESS 时
     * 追加 {@code state = AUDITING} 限制 (仅审核中可改), 与旧实现逐字一致。</p>
     *
     * @param query 查询条件
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<AccountWithdrawRecordDO> getLw(TripartiteWithdrawRecordQuery query) {
        BaseLambdaQueryWrapper<AccountWithdrawRecordDO> wrapper = new BaseLambdaQueryWrapper<>(AccountWithdrawRecordDO.class);
        wrapper.notEmptyEq(AccountWithdrawRecordDO::getId, query.getWithdrawId());
        wrapper.eq(query.getState() != null && query.getState() != AuditEnum.WithdrawSate.SUCCESS,
                AccountWithdrawRecordDO::getState, AuditEnum.WithdrawSate.AUDITING);
        wrapper.notEmptyIn(AccountWithdrawRecordDO::getAccountId, query.getAccountIdList());
        return wrapper;
    }
}
