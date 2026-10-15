package com.newzkl.platform.base.biz.content.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.content.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Component;
import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdListRpcQuery;

import java.util.List;

@Component("contentAccountApi")
public class AccountApiImpl implements AccountApi {

    @RpcReference
    private AccountFacade accountFacade;

    /**
     * 按账户ID批量查询账户信息
     *
     * @param accountIdList 账户ID列表
     * @return 账户信息列表, 恒非 null
     */
    @Override
    public List<AccountGroupVO> listAccountByIds(List<Long> accountIdList) {
        return accountFacade.listAccountByIds(AccountIdListRpcQuery.of(AccountEnum.Client.CHANNEL, accountIdList));
    }
}
