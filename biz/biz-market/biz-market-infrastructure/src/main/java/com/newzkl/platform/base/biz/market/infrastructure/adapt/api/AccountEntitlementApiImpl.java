package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountEntitlementFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementActivateRpcReq;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcVO;
import com.newzkl.platform.base.biz.market.domain.adapt.api.AccountEntitlementApi;
import com.newzkl.platform.base.biz.market.model.dto.market.AccountEntitlementActivateDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.AccountEntitlementDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

/**
 * {@code AccountEntitlementApi} 实现
 */
@Component("marketAccountEntitlementApi")
public class AccountEntitlementApiImpl implements AccountEntitlementApi {

    @RpcReference
    private AccountEntitlementFacade accountEntitlementFacade;

    @Override
    public AccountEntitlementDTO activate(AccountEntitlementActivateDTO req) {
        AccountEntitlementActivateRpcReq rpcReq = TransferUtils.transfer(req, AccountEntitlementActivateRpcReq::new);
        AccountEntitlementRpcVO entitlement = accountEntitlementFacade.activate(rpcReq);
        return TransferUtils.transfer(entitlement, AccountEntitlementDTO.class);
    }
}
