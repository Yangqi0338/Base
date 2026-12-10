package com.newzkl.platform.base.biz.tenant.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.InitFinanceReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseAlterRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseRechargeWithTermRpcReq;
import com.newzkl.platform.base.biz.tenant.domain.adapt.api.TenantPurchaseApi;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 通过账户财务服务读写租户采购金
 *
 * @author KC
 */
@Service
public class TenantPurchaseApiImpl implements TenantPurchaseApi {

    @RpcReference
    private PurseFacade purseFacade;

    @Override
    public void initChannelPurchase(Long channelId, String accountName) {
        InitFinanceReq req = new InitFinanceReq();
        req.setAccountId(channelId);
        req.setAccountName(accountName);
        req.setPurseUser(PurseEnum.User.CHANNEL);
        purseFacade.initChannelPurchasePurse(req);
    }

    @Override
    public Map<Long, Long> queryChannelPurchaseBalances(List<Long> channelIds) {
        if (channelIds.isEmpty()) {
            return Map.of();
        }
        AccountPurseRpcQuery query = new AccountPurseRpcQuery();
        query.setAccountIdList(channelIds);
        query.setIdentity(AccountEnum.Identity.CHANNEL);
        query.setPurseType(PurseEnum.Type.CHANNEL_PURCHASE);
        return purseFacade.queryAccountPurse(query).stream()
                .collect(Collectors.toMap(PurseBalanceRpcVO::getAccountId, purse -> purse.getAmount().getCent()));
    }

    @Override
    public void deductChannelPurchase(Long channelId, long amount, String orderNo) {
        deduct(channelId, PurseEnum.Type.CHANNEL_PURCHASE, amount, orderNo, "分发订单派发扣款");
    }

    @Override
    public long queryPurchaseBalance(Long accountId) {
        AccountPurseRpcQuery query = new AccountPurseRpcQuery();
        query.setAccountId(accountId);
        query.setIdentity(AccountEnum.Identity.CHANNEL);
        query.setPurseType(PurseEnum.Type.PURCHASE);

        List<PurseBalanceRpcVO> balances = purseFacade.queryAccountPurse(query);
        if (CollUtil.isEmpty(balances)) {
            return 0L;
        }
        PurseBalanceRpcVO purchasePurse = CollUtil.getFirst(balances);
        if (purchasePurse == null || purchasePurse.getAmount() == null) {
            return 0L;
        }
        return purchasePurse.getAmount().getCent();
    }

    @Override
    public void rechargePurchase(Long accountId, long amount) {
        PurseRechargeWithTermRpcReq request = new PurseRechargeWithTermRpcReq();
        request.setAccountId(accountId);
        request.setIdentity(AccountEnum.Identity.CHANNEL);
        request.setAmount(Money.of(amount));
        request.setAlterType(PurseEnum.AlterType.RECHARGE);
        request.setRemark("租户采购金充值");
        purseFacade.purseRechargeWithTerm(request);
    }

    @Override
    public void deductPurchase(Long accountId, long amount, String remark) {
        deduct(accountId, PurseEnum.Type.PURCHASE, amount, null, remark);
    }

    private void deduct(Long accountId, PurseEnum.Type purseType, long amount, String orderNo, String remark) {
        PurseAlterRpcReq request = new PurseAlterRpcReq();
        request.setAccountId(accountId);
        request.setIdentity(AccountEnum.Identity.CHANNEL);
        request.setPurseType(purseType);
        request.setAmount(Money.of(amount));
        request.setAlterType(PurseEnum.AlterType.ORDER_PAY);
        request.setBizNo(orderNo);
        request.setRemark(remark);
        purseFacade.purseDeduct(request);
    }
}
