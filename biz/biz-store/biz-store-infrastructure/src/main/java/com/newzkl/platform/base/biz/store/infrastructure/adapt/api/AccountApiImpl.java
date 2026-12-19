package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.AccountPhoneRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.MemberNicknameRpcQuery;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountGroupInfo;
import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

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
    public List<Long> queryAccountIdsByPhone(String phone) {
        if (StrUtil.isBlank(phone)) {
            return List.of();
        }
        return accountFacade.queryAccountIdsByPhone(AccountPhoneRpcQuery.of(phone));
    }

    @Override
    public Map<Long, AccountInfo> queryAccountsByIds(List<Long> accountIdList) {
        if (CollUtil.isEmpty(accountIdList)) {
            return Collections.emptyMap();
        }
        List<AccountGroupVO> accountList = accountFacade.listAccountByIds(
                AccountIdListRpcQuery.of(null, accountIdList));
        if (CollUtil.isEmpty(accountList)) {
            return Collections.emptyMap();
        }
        return accountList.stream()
                .filter(Objects::nonNull)
                .filter(vo -> vo.getId() != null)
                .collect(Collectors.toMap(AccountGroupVO::getId,
                        vo -> TransferUtils.transfer(vo, AccountInfo.class), (first, second) -> first));
    }

    @Override
    public Map<Long, AccountInfo> queryChannel(List<Long> accountIdList) {
        return accountFacade.listAccountByIds(
                AccountIdListRpcQuery.of(AccountEnum.Client.CHANNEL, accountIdList)
                ).stream().collect(CommonUtil.toMap(AccountGroupVO::getId,
                (vo)-> TransferUtils.transfer(vo, AccountInfo.class)));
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
