package com.newzkl.platform.base.biz.order.infrastructure.adapt.repository.order;

import com.newzkl.platform.base.biz.order.infrastructure.assembler.OrderAssembler;
import com.newzkl.platform.base.biz.order.infrastructure.dao.order.DeliverDAO;
import com.newzkl.platform.base.biz.order.infrastructure.dao.order.OrderDAO;
import com.newzkl.platform.base.biz.order.infrastructure.dao.order.OrderStateRecordDAO;
import com.newzkl.platform.base.biz.order.infrastructure.dao.order.SkuOrderDAO;
import com.newzkl.platform.base.biz.order.model.dto.MemberDealStatDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 会员累计成交统计仓储查询测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("会员累计成交统计仓储查询")
class OrderRepositoryImplMemberDealStatTest {

    @Mock
    private OrderDAO orderDAO;

    @Mock
    private SkuOrderDAO skuOrderDAO;

    @Mock
    private DeliverDAO deliverDAO;

    @Mock
    private OrderStateRecordDAO orderStateRecordDAO;

    @Mock
    private OrderAssembler orderAssembler;

    private OrderRepositoryImpl orderRepository;

    @BeforeEach
    void setUp() {
        orderRepository = new OrderRepositoryImpl(orderDAO, skuOrderDAO, deliverDAO, orderStateRecordDAO, orderAssembler);
    }

    @Test
    @DisplayName("空会员列表不查询数据库")
    void memberDealStats_emptyMemberIdsSkipsDao() {
        assertTrue(orderRepository.memberDealStats(List.of()).isEmpty());
        verifyNoInteractions(orderDAO);
    }

    @Test
    @DisplayName("按会员订单口径调用聚合查询")
    void memberDealStats_delegatesWithMemberOrderType() {
        MemberDealStatDTO stat = new MemberDealStatDTO();
        stat.setMemberId(100L);
        stat.setCountDealNumber(3);
        stat.setCountDealAmount(Money.of(12345L));
        when(orderDAO.memberDealStats(List.of(100L), OrderEnum.OrderType.MEMBER.getCode()))
                .thenReturn(List.of(stat));

        List<MemberDealStatDTO> result = orderRepository.memberDealStats(List.of(100L));

        assertEquals(1, result.size());
        assertSame(stat, result.getFirst());
        verify(orderDAO).memberDealStats(List.of(100L), OrderEnum.OrderType.MEMBER.getCode());
    }
}
