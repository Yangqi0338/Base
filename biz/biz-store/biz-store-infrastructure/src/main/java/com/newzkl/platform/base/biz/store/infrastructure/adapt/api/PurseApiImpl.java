package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcVO;
import com.newzkl.platform.base.biz.finance.facade.model.PurseBalanceRpcVO;
import com.newzkl.platform.base.biz.store.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.store.model.dto.StoreBankAccountDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code PurseApi} 的跨域实现
 *
 * @author KC
 */
@Component("storePurseApi")
public class PurseApiImpl implements PurseApi {

    @RpcReference
    private PurseFacade purseFacade;

    @Override
    public Money queryChannelPurchaseBalance(Long channelId) {
        if (channelId == null) {
            return Money.ZERO;
        }
        AccountPurseRpcQuery query = new AccountPurseRpcQuery();
        query.setAccountId(channelId);
        query.setIdentity(AccountEnum.Identity.CHANNEL);
        query.setPurseType(PurseEnum.Type.CHANNEL_PURCHASE);
        List<PurseBalanceRpcVO> purseList = purseFacade.queryAccountPurse(query);
        if (CollUtil.isEmpty(purseList)) {
            return Money.ZERO;
        }
        long cent = 0L;
        for (PurseBalanceRpcVO purse : purseList) {
            if (purse != null && purse.getAmount() != null) {
                cent += purse.getAmount().getCent();
            }
        }
        return Money.of(cent);
    }

    @Override
    public StoreBankAccountDTO queryStoreBankAccount(Long channelId) {
        if (channelId == null) {
            return null;
        }
        AccountTripartitePurseRpcVO openAccount = purseFacade.queryAccountTripartitePurse(
                AccountTripartitePurseRpcQuery.of(channelId));
        StoreBankAccountDTO bankAccount = new StoreBankAccountDTO();
        bankAccount.setBankNo(openAccount.getBankNo());
        bankAccount.setUserStatus(openAccount.getUserStatus());
        bankAccount.setAccountName(openAccount.getAccountName());
        return bankAccount;
    }
}
