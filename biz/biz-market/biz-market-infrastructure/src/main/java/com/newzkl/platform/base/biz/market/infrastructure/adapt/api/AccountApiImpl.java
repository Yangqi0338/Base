package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdRpcQuery;
import com.newzkl.platform.base.biz.market.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Service;

/**
 * 账号域出站端口实现 (调用 biz-account 域)
 *
 * @author noah
 */
@Service("marketAccountApi")
public class AccountApiImpl implements AccountApi {

    @RpcReference
    private AccountFacade accountFacade;

    @Override
    public String pidListByAccountId(Long accountId) {
        if (accountId == null) {
            return null;
        }
        // 分佣只发生在 C 端会员邀请链, 固定 USER 端
        AccountGroupVO account = accountFacade.accountInfo(AccountIdRpcQuery.of(AccountEnum.Client.USER, accountId));
        return account == null ? null : account.getPidList();
    }
}
