package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.CciCommissionApi;
import com.newzkl.platform.base.biz.market.facade.CciCommissionFacade;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionEnteredRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionEnteredRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionSumRpcQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * CCI 分佣查询跨域适配
 *
 * <p>活动插件缺席 (facade null) 时静默降级: 待入分佣为 0、已入分佣为空集, 不抛异常</p>
 *
 * @author noah
 */
@Slf4j
@Service
public class CciCommissionApiImpl implements CciCommissionApi {

    @RpcReference
    private CciCommissionFacade cciCommissionFacade;

    @Override
    public Money sumPendingCommission(PurseEnum.Type purseType, Long accountId) {
        if (cciCommissionFacade == null) {
            log.warn("CCI 活动插件缺席, 待入分佣降级为 0, purseType={}, accountId={}", purseType, accountId);
            return Money.ZERO;
        }
        Money sum = cciCommissionFacade.sumPendingCommission(CciCommissionSumRpcQuery.of(purseType.getCode(), accountId));
        return sum == null ? Money.ZERO : sum;
    }

    @Override
    public Map<Long, Money> listEnteredCommission(PurseEnum.Type purseType, List<Long> accountIds) {
        if (cciCommissionFacade == null) {
            log.warn("CCI 活动插件缺席, 已入分佣降级为空集, purseType={}", purseType);
            return Collections.emptyMap();
        }
        if (accountIds == null || accountIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<CciCommissionEnteredRpcVO> sums = cciCommissionFacade.listEnteredCommission(
                CciCommissionEnteredRpcQuery.of(purseType.getCode(), accountIds));
        return sums == null ? Collections.emptyMap() : sums.stream().collect(Collectors.toMap(
                CciCommissionEnteredRpcVO::getAccountId,
                vo -> Money.isNull(vo.getAmount()) ? Money.ZERO : vo.getAmount(),
                (a, b) -> a));
    }
}
