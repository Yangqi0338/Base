package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.MemberNicknameRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.WxOpenIdRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component("orderAccountApi")
public class AccountApiImpl implements AccountApi {

    @RpcReference
    private AccountFacade accountFacade;

    @Override
    public List<AccountGroupVO> listAccountByIds(List<Long> accountIdList) {
        return accountFacade.listAccountByIds(AccountIdListRpcQuery.of(AccountEnum.Client.USER, accountIdList));
    }

    @Override
    public List<Long> queryMember(String nickname) {
        return accountFacade.queryMember(MemberNicknameRpcQuery.of(nickname));
    }

    @Override
    public AccountGroupVO accountInfo(Long accountId) {
        return accountFacade.accountInfo(AccountIdRpcQuery.of(AccountEnum.Client.USER, accountId));
    }

    @Override
    public AccountGroupVO channelInfo(Long accountId) {
        return accountFacade.accountInfo(AccountIdRpcQuery.of(AccountEnum.Client.CHANNEL, accountId));
    }

    @Override
    public String queryWxOpenId(Long memberId) {
        return accountFacade.queryWxOpenId(WxOpenIdRpcQuery.of(memberId, AccountEnum.Identity.MEMBER));
    }


}
