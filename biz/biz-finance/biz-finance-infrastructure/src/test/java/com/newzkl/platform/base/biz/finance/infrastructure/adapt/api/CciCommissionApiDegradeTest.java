package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CCI 分佣查询跨域适配降级测试
 *
 * <p>活动插件缺席场景: {@code @RpcReference} 字段单测环境自然为 null, 待入分佣降级为 0、已入分佣降级为空集, 不抛异常</p>
 *
 * @author noah
 */
class CciCommissionApiDegradeTest {

    @Test
    @DisplayName("活动插件缺席: sumPendingCommission 降级为 0")
    void sumPendingCommissionShouldDegradeToZeroWhenFacadeAbsent() {
        CciCommissionApiImpl api = new CciCommissionApiImpl();

        Money sum = api.sumPendingCommission(PurseEnum.Type.CCI, 100L);

        assertEquals(Money.ZERO, sum);
    }

    @Test
    @DisplayName("活动插件缺席: listEnteredCommission 降级为空集")
    void listEnteredCommissionShouldDegradeToEmptyWhenFacadeAbsent() {
        CciCommissionApiImpl api = new CciCommissionApiImpl();

        Map<Long, Money> entered = api.listEnteredCommission(PurseEnum.Type.BALANCE, List.of(1L, 2L));

        assertTrue(entered.isEmpty());
    }
}
