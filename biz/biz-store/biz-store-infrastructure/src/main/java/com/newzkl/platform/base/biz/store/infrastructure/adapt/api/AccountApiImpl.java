package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.ChannelFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.ChannelBaseRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.ChannelBaseVO;
import com.newzkl.platform.base.biz.account.facade.model.MemberNicknameRpcQuery;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountBaseInfo;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountGroupInfo;
import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.facade.ChannelStoreVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * {@code AccountApi} 实现
 *
 * @author KC
 */
@Component("storeAccountApi")
public class AccountApiImpl implements AccountApi {

    @RpcReference
    private AccountFacade accountFacade;

    @Override
    public List<Long> queryMember(String nickname) {
        return accountFacade.queryMember(MemberNicknameRpcQuery.of(nickname));
    }

    @Override
    public List<AccountGroupInfo> queryMemberByAccountIdList(List<Long> accountIdList) {
        List<AccountGroupVO> accountList = accountFacade.listAccountByIds(
                AccountIdListRpcQuery.of(AccountEnum.Client.USER, accountIdList));
        return TransferUtils.transfers(accountList, AccountGroupInfo.class);
    }

    @Override
    public Map<Long, AccountInfo> queryChannel(List<Long> accountIdList) {
        return accountFacade.listAccountByIds(
                AccountIdListRpcQuery.of(AccountEnum.Client.CHANNEL, accountIdList)
                ).stream().collect(CommonUtil.toMap(AccountGroupVO::getId,
                (vo)-> TransferUtils.transfer(vo, AccountInfo.class)));
    }

    @Override
    public List<Long> querySupplier(String supplierName) {
        if (StrUtil.isBlank(supplierName)) {
            return List.of();
        }
        return accountFacade.querySupplier(MemberNicknameRpcQuery.of(supplierName));
    }

    @Override
    public Map<Long, AccountInfo> querySupplierByIds(List<Long> accountIdList) {
        if (CollUtil.isEmpty(accountIdList)) {
            return Map.of();
        }
        return accountFacade.listAccountByIds(
                AccountIdListRpcQuery.of(AccountEnum.Client.SUPPLIER, accountIdList)
                ).stream().collect(CommonUtil.toMap(AccountGroupVO::getId,
                (vo) -> TransferUtils.transfer(vo, AccountInfo.class)));
    }
}
