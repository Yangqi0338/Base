package com.newzkl.platform.base.biz.supplier.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountRpcQuery;
import com.newzkl.platform.base.biz.supplier.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 供应商账号出站端口实现
 *
 * <p>infrastructure 层委托 {@link AccountFacade}，domain 不直接依赖 account。</p>
 *
 * @author KC
 */
@Component("supplierAccountApi")
public class AccountApiImpl implements AccountApi {

    @RpcReference
    private AccountFacade accountFacade;

    @Override
    public boolean editAccount(AccountRpcVO account) {
        return accountFacade.accountEdit(account);
    }

    @Override
    public List<AccountRpcVO> accountInfoByIds(List<Long> accountIds) {
        AccountRpcQuery query = new AccountRpcQuery();
        query.setClient(AccountEnum.Client.SUPPLIER);
        query.setIdList(accountIds);
        return accountFacade.accountInfoList(query);
    }
}
