package com.newzkl.platform.base.biz.order.application.rpc;

import com.newzkl.platform.base.biz.order.application.service.CommitOrder;
import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.facade.model.order.MemberDealStatRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.order.MemberDealStatRpcVO;
import com.newzkl.platform.base.biz.order.model.dto.MemberDealStatDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 订单 Facade 会员累计成交统计查询测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单 Facade 会员累计成交统计查询")
class OrderFacadeImplMemberDealStatTest {

    @Mock
    private OrderService orderService;

    @Mock
    private OrderDomain orderDomain;

    @Mock
    private LocalMessageApi localMessageApi;

    @Mock
    private QueryService queryService;

    @Mock
    private CommitOrder commitOrder;

    @Mock
    private GoodsApi goodsApi;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private RefundRepository refundRepository;

    @InjectMocks
    private OrderFacadeImpl orderFacade;

    @Test
    @DisplayName("批量映射会员累计成交笔数与金额")
    void memberDealStats_mapsMemberStat() {
        MemberDealStatDTO stat = new MemberDealStatDTO();
        stat.setMemberId(100L);
        stat.setCountDealNumber(3);
        stat.setCountDealAmount(Money.of(12345L));
        when(orderRepository.memberDealStats(List.of(100L))).thenReturn(List.of(stat));

        List<MemberDealStatRpcVO> result = orderFacade.memberDealStats(
                MemberDealStatRpcQuery.of(List.of(100L)));

        assertEquals(1, result.size());
        assertEquals(100L, result.getFirst().getMemberId());
        assertEquals(3, result.getFirst().getCountDealNumber());
        assertEquals(Money.of(12345L), result.getFirst().getCountDealAmount());
        verify(orderRepository).memberDealStats(List.of(100L));
    }

    @Test
    @DisplayName("空会员列表不触发仓储查询")
    void memberDealStats_emptyMemberIdsSkipsRepository() {
        assertTrue(orderFacade.memberDealStats(MemberDealStatRpcQuery.of(List.of())).isEmpty());
        verifyNoInteractions(orderRepository);
    }
}
