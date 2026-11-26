package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.CciCommissionApi;
import com.newzkl.platform.base.biz.market.facade.CciCommissionFacade;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionEnteredRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionEnteredRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionSumRpcQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CciCommissionApiImpl implements CciCommissionApi {

    @RpcReference
    private CciCommissionFacade cciCommissionFacade;

    @Override
    public Money sumPendingCommission(PurseEnum.Type purseType, Long accountId) {
        return cciCommissionFacade.sumPendingCommission(CciCommissionSumRpcQuery.of(purseType.getCode(), accountId));
    }

    @Override
    public Map<Long, Money> listEnteredCommission(PurseEnum.Type purseType, List<Long> accountIds) {
        if (accountIds == null || accountIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<CciCommissionEnteredRpcVO> sums = cciCommissionFacade.listEnteredCommission(
                CciCommissionEnteredRpcQuery.of(purseType.getCode(), accountIds));
        return sums.stream().collect(Collectors.toMap(
                CciCommissionEnteredRpcVO::getAccountId,
                vo -> Money.isNull(vo.getAmount()) ? Money.ZERO : vo.getAmount(),
                (a, b) -> a));
    }
}
