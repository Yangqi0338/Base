package com.newzkl.platform.base.biz.auth.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountEntitlementFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcVO;
import com.newzkl.platform.base.biz.auth.domain.adapt.api.AccountEntitlementApi;
import com.newzkl.platform.base.biz.auth.model.oauth.dto.EntitlementDTO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import org.springframework.stereotype.Service;

/**
 * {@link AccountEntitlementApi} 出站实现, 经 {@link AccountEntitlementFacade} 跨域取生效权益
 *
 * @author KC
 */
@Service
public class AccountEntitlementApiImpl implements AccountEntitlementApi {

    @RpcReference
    private AccountEntitlementFacade accountEntitlementFacade;

    @Override
    public EntitlementDTO currentEntitlement(Long accountId, AccountEnum.Client client) {
        AccountEntitlementRpcQuery query = new AccountEntitlementRpcQuery();
        query.setAccountId(accountId);
        query.setClient(client);
        query.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
        AccountEntitlementRpcVO entitlement = accountEntitlementFacade.current(query);
        if (entitlement == null) {
            return null;
        }
        EntitlementDTO servicePackage = new EntitlementDTO();
        servicePackage.setEntitlementName(entitlement.getEntitlementName());
        servicePackage.setExpireTime(entitlement.getEndTime());
        return servicePackage;
    }
}
