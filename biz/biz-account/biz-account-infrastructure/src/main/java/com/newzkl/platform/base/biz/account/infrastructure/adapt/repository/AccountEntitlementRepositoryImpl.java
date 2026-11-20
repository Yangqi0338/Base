package com.newzkl.platform.base.biz.account.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.account.domain.repository.AccountEntitlementRepository;
import com.newzkl.platform.base.biz.account.infrastructure.dao.AccountEntitlementDAO;
import com.newzkl.platform.base.biz.account.infrastructure.entity.AccountEntitlementDO;
import com.newzkl.platform.base.biz.account.model.entitlement.vo.EntitlementVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 账号权益仓储实现
 *
 * @author KC
 */
@Repository("accountEntitlementRepositoryImpl")
@RequiredArgsConstructor
public class AccountEntitlementRepositoryImpl implements AccountEntitlementRepository {

    private final AccountEntitlementDAO accountEntitlementDAO;

    @Override
    public EntitlementVO detail(Long accountId, AccountEnum.Client client, PrivilegeEnum.PlanType planType) {
        AccountEntitlementDO entity = accountEntitlementDAO.selectByKey(accountId, client, planType);
        return TransferUtils.transfer(entity, EntitlementVO.class);
    }

    @Override
    public List<EntitlementVO> list(Long accountId, AccountEnum.Client client) {
        List<AccountEntitlementDO> entities = accountEntitlementDAO.selectByAccount(accountId, client);
        return TransferUtils.transfers(entities, EntitlementVO.class);
    }

    @Override
    public Long save(EntitlementVO entitlement) {
        AccountEntitlementDO entity = TransferUtils.transfer(entitlement, AccountEntitlementDO::new);
        accountEntitlementDAO.insertOrUpdate(entity);
        return entity.getId();
    }

    @Override
    public int expire(LocalDateTime now) {
        return accountEntitlementDAO.expire(now);
    }
}
