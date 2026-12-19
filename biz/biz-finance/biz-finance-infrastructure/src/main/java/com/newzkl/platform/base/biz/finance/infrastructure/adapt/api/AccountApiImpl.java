package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.MemberNicknameRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.WxOpenIdRpcQuery;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.common.ddd.facade.ChannelRegisterReq;
import com.newzkl.platform.base.biz.finance.model.support.api.UpIdRes;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code AccountApi} 默认兜底实现
 *
 * @author KC
 */
@Component("financeAccountApi")
public class AccountApiImpl implements AccountApi {

    @RpcReference
    private AccountFacade accountFacade;

    @Override
    public AccountGroupVO account(AccountEnum.Client client, Long accountId) {
        return accountFacade.accountInfo(AccountIdRpcQuery.of(client, accountId));
    }

    @Override
    public List<AccountGroupVO> accounts(AccountEnum.Client client, List<Long> accountIds) {
        if (accountIds == null || accountIds.isEmpty()) {
            return List.of();
        }
        return accountFacade.listAccountByIds(AccountIdListRpcQuery.of(client, accountIds));
    }

    @Override
    public List<Long> queryMemberAccountIdsByNickname(String nickname) {
        if (nickname == null || nickname.isBlank()) {
            return List.of();
        }
        List<Long> ids = accountFacade.queryMember(MemberNicknameRpcQuery.of(nickname));
        return ids == null ? List.of() : ids;
    }

    @Override
    public UpIdRes upId(AccountEnum.Client client, Long accountId) {
        return null;
    }

    @Override
    public Integer limitAmount(Long accountId) {
        return 0;
    }

    @Override
    public void registerChannel(ChannelRegisterReq req) {
        accountFacade.registerChannel(req);
    }

    @Override
    public String queryWxOpenId(Long accountId) {
        return accountFacade.queryWxOpenId(WxOpenIdRpcQuery.of(accountId, null));
    }
}
