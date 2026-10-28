package com.newzkl.platform.base.biz.goods.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdListRpcQuery;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.AccountBriefApi;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code AccountBriefApi} 的跨域实现
 *
 * <p>经 {@link AccountFacade} 调 biz-account 账号能力。</p>
 *
 * @author guozr
 */
@Slf4j
@Component("goodsAccountBriefApi")
public class AccountBriefApiImpl implements AccountBriefApi {

    @RpcReference
    private AccountFacade accountFacade;

    @Override
    public Map<Long, String> accountNameByIds(List<Long> accountIdList) {
        if (CollUtil.isEmpty(accountIdList)) {
            return Collections.emptyMap();
        }
        // spu.accountId 均为供应商身份账号, 按供应商端批量查
        List<AccountGroupVO> accountList = accountFacade.listAccountByIds(
                AccountIdListRpcQuery.of(AccountEnum.Client.SUPPLIER, accountIdList));
        if (CollUtil.isEmpty(accountList)) {
            log.debug("[goods][account] 供应商名称批量查询无结果 accountCount={}", accountIdList.size());
            return Collections.emptyMap();
        }
        Map<Long, String> nameMap = new HashMap<>();
        for (AccountGroupVO vo : accountList) {
            if (vo.getId() != null) {
                nameMap.put(vo.getId(), vo.getNickname());
            }
        }
        return nameMap;
    }
}
