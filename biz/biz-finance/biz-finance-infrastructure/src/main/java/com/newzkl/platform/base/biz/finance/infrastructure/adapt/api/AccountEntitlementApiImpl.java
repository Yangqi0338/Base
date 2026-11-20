package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountEntitlementFacade;
import com.newzkl.platform.base.biz.account.facade.PrivilegeLevelFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementActivateRpcReq;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcVO;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelRpcVO;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountEntitlementApi;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import org.springframework.stereotype.Component;

/**
 * {@code AccountEntitlementApi} 实现
 *
 * @author KC
 */
@Component("financeAccountEntitlementApi")
public class AccountEntitlementApiImpl implements AccountEntitlementApi {

    @RpcReference
    private AccountEntitlementFacade accountEntitlementFacade;

    @RpcReference
    private PrivilegeLevelFacade privilegeLevelFacade;

    @Override
    public PrivilegeLevelRpcVO level(Long levelId) {
        PrivilegeLevelRpcQuery query = new PrivilegeLevelRpcQuery();
        query.setLevelId(levelId);
        return privilegeLevelFacade.getLevel(query);
    }

    @Override
    public AccountEntitlementRpcVO current(Long accountId, AccountEnum.Client client,
                                           PrivilegeEnum.PlanType planType) {
        AccountEntitlementRpcQuery query = new AccountEntitlementRpcQuery();
        query.setAccountId(accountId);
        query.setClient(client);
        query.setPlanType(planType);
        return accountEntitlementFacade.current(query);
    }

    @Override
    public AccountEntitlementRpcVO activate(AccountEntitlementActivateRpcReq req) {
        return accountEntitlementFacade.activate(req);
    }
}
