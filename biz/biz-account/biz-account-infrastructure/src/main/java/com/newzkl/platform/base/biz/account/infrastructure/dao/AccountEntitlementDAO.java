package com.newzkl.platform.base.biz.account.infrastructure.dao;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.account.infrastructure.entity.AccountEntitlementDO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.EntitlementEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 账号权益 DAO
 *
 * @author KC
 */
@Mapper
public interface AccountEntitlementDAO extends BaseMapper<AccountEntitlementDO> {

    /**
     * 按账号 + 端 + 权益场景查询当前权益行
     *
     * @param accountId 账号ID
     * @param client    端
     * @param planType  权益场景
     * @return 权益行, 不存在返回 null
     */
    default AccountEntitlementDO selectByKey(Long accountId, AccountEnum.Client client,
                                             PrivilegeEnum.PlanType planType) {
        LambdaQueryWrapper<AccountEntitlementDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AccountEntitlementDO::getAccountId, accountId)
                .eq(AccountEntitlementDO::getClient, client)
                .eq(AccountEntitlementDO::getPlanType, planType);
        return selectOne(wrapper);
    }

    /**
     * 按账号 + 端查询全部权益行
     *
     * @param accountId 账号ID
     * @param client    端
     * @return 权益行列表, 无数据返回空集合
     */
    default List<AccountEntitlementDO> selectByAccount(Long accountId, AccountEnum.Client client) {
        LambdaQueryWrapper<AccountEntitlementDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AccountEntitlementDO::getAccountId, accountId)
                .eq(AccountEntitlementDO::getClient, client);
        return selectList(wrapper);
    }

    /**
     * 把已过期的生效权益批量刷为已过期
     *
     * @param now 当前时间
     * @return 更新行数
     */
    default int expire(LocalDateTime now) {
        LambdaUpdateWrapper<AccountEntitlementDO> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(AccountEntitlementDO::getState, EntitlementEnum.State.ACTIVE)
                .lt(AccountEntitlementDO::getEndTime, now)
                .set(AccountEntitlementDO::getState, EntitlementEnum.State.EXPIRED);
        return update(null, wrapper);
    }
}
