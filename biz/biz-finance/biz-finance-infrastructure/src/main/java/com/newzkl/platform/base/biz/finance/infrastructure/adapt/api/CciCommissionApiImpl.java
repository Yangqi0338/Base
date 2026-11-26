package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.CciCommissionApi;
import com.newzkl.platform.base.biz.market.facade.CciCommissionFacade;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionSumRpcQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.springframework.stereotype.Service;

@Service
public class CciCommissionApiImpl implements CciCommissionApi {

    @RpcReference
    private CciCommissionFacade cciCommissionFacade;

    @Override
    public Money sumPendingCommission(PurseEnum.Type purseType, Long accountId) {
        return cciCommissionFacade.sumPendingCommission(CciCommissionSumRpcQuery.of(purseType.getCode(), accountId));
    }
}
