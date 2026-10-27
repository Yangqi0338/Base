package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.LevelFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.LevelPermissionRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.WxOpenIdRpcQuery;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.common.ddd.facade.ChannelRegisterReq;
import com.newzkl.platform.base.biz.finance.model.support.api.UpIdRes;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.facade.PermissionRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Component;

/**
 * {@code AccountApi} 默认兜底实现
 *
 * @author KC
 */
@Component("financeAccountApi")
public class AccountApiImpl implements AccountApi {

    @RpcReference
    private AccountFacade accountFacade;

    @RpcReference
    private LevelFacade levelFacade;

    @Override
    public AccountGroupVO account(AccountEnum.Client client, Long accountId) {
        return accountFacade.accountInfo(AccountIdRpcQuery.of(client, accountId));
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
    public PermissionRpcVO levelPermissionVO(AccountEnum.Identity identity, Integer level) {
        return levelFacade.levelPermissionVO(LevelPermissionRpcQuery.of(identity, level));
    }

    @Override
    public String queryWxOpenId(Long accountId) {
        return accountFacade.queryWxOpenId(WxOpenIdRpcQuery.of(accountId, null));
    }
}
