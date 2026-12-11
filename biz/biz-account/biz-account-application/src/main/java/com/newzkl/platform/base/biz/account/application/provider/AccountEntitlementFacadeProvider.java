package com.newzkl.platform.base.biz.account.application.provider;

import com.newzkl.platform.base.biz.account.application.service.AccountEntitlementService;
import com.newzkl.platform.base.biz.account.domain.service.AccountEntitlementDomain;
import com.newzkl.platform.base.biz.account.facade.AccountEntitlementFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementActivateRpcReq;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcVO;
import com.newzkl.platform.base.biz.account.model.entitlement.req.EntitlementActivateReq;
import com.newzkl.platform.base.biz.account.model.entitlement.res.EntitlementRes;
import com.newzkl.platform.base.biz.account.model.entitlement.vo.EntitlementVO;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 账号权益契约实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class AccountEntitlementFacadeProvider implements AccountEntitlementFacade {

    private final AccountEntitlementDomain entitlementDomain;

    private final AccountEntitlementService accountEntitlementService;

    @Override
    @DistributedLock(key = "'entitlement:' + #req.accountId + ':' + #req.client + ':' + #req.planType")
    public AccountEntitlementRpcVO activate(AccountEntitlementActivateRpcReq req) {
        EntitlementActivateReq activateReq = TransferUtils.transfer(req, EntitlementActivateReq::new);
        EntitlementVO entitlement = entitlementDomain.activate(activateReq);
        return TransferUtils.transfer(entitlement, AccountEntitlementRpcVO::new);
    }

    @Override
    public AccountEntitlementRpcVO current(AccountEntitlementRpcQuery query) {
        EntitlementVO entitlement = entitlementDomain.current(query.getAccountId(), query.getClient(),
                query.getPlanType());
        return entitlement == null ? null : TransferUtils.transfer(entitlement, AccountEntitlementRpcVO::new);
    }

    @Override
    public AccountEntitlementRpcVO currentDetail(AccountEntitlementRpcQuery query) {
        EntitlementRes entitlement = accountEntitlementService.current(query.getAccountId(), query.getClient(),
                query.getPlanType());
        return entitlement == null ? null : TransferUtils.transfer(entitlement, AccountEntitlementRpcVO::new);
    }

    @Override
    public List<AccountEntitlementRpcVO> currentList(AccountEntitlementListRpcQuery query) {
        List<EntitlementVO> entitlements = entitlementDomain.currentList(query.getAccountId(), query.getClient());
        return TransferUtils.transfers(entitlements, AccountEntitlementRpcVO.class);
    }
}
