package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.domain.adapt.api.MemberDealStatVO;
import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.biz.order.facade.model.order.MemberDealStatRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.order.MemberDealStatRpcVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 账号域会员累计成交统计端口适配测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("账号域会员累计成交统计端口适配")
class MemberDealStatApiImplTest {

    @Mock
    private OrderFacade orderFacade;

    @Test
    @DisplayName("批量映射订单 Facade 成交统计结果")
    void memberDealStats_mapsOrderFacadeResult() {
        MemberDealStatRpcVO stat = new MemberDealStatRpcVO();
        stat.setMemberId(100L);
        stat.setCountDealNumber(3);
        stat.setCountDealAmount(Money.of(12345L));
        when(orderFacade.memberDealStats(MemberDealStatRpcQuery.of(List.of(100L)))).thenReturn(List.of(stat));
        MemberDealStatApiImpl memberDealStatApi = new MemberDealStatApiImpl();
        ReflectionTestUtils.setField(memberDealStatApi, "orderFacade", orderFacade);

        Map<Long, MemberDealStatVO> result = memberDealStatApi.memberDealStats(List.of(100L));

        assertEquals(1, result.size());
        assertEquals(3, result.get(100L).getCountDealNumber());
        assertEquals(Money.of(12345L), result.get(100L).getCountDealAmount());
        verify(orderFacade).memberDealStats(MemberDealStatRpcQuery.of(List.of(100L)));
    }

    @Test
    @DisplayName("空会员列表不调用订单 Facade")
    void memberDealStats_emptyMemberIdsSkipsFacade() {
        MemberDealStatApiImpl memberDealStatApi = new MemberDealStatApiImpl();
        ReflectionTestUtils.setField(memberDealStatApi, "orderFacade", orderFacade);

        Map<Long, MemberDealStatVO> result = memberDealStatApi.memberDealStats(List.of());

        assertTrue(result.isEmpty());
        verifyNoInteractions(orderFacade);
    }
}
