package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.CciActivityApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundOperationRecordRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciOrderActivityDTO;
import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CCI 活动订单售后类型拦截测试
 *
 * <p>覆盖活动配置限制项与售后类型映射拦截(仅退款/退货退款)、类型不匹配放行、普通单不影响既有状态校验次序;
 * 活动数据读源为活动订单关联表 (原订单快照列迁出)</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("CCI 活动订单售后类型拦截")
class RefundDomainCciAfterSaleGuardTest {

    /** 订单ID */
    private static final Long ORDER_ID = 88004L;

    @Mock
    private RefundRepository refundRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private AccountApi accountApi;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private SupplierApi supplierApi;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private DictApi dictApi;
    @Mock
    private RefundOperationRecordRepository refundOperationRecordRepository;
    @Mock
    private CciActivityApi cciActivityApi;

    /**
     * 构造被测领域服务(与存量测试同参构造)
     */
    private RefundDomainImpl domain() {
        return new RefundDomainImpl(refundRepository, orderRepository, accountApi, goodsApi, supplierApi,
                localMessageApi, cciActivityApi, dictApi, refundOperationRecordRepository);
    }

    @Test
    @DisplayName("① 关联表含 NO_REFUND_ONLY: 仅退款被拦截且不查询 SKU 售后信息")
    void shouldRejectRefundOnlyWhenLimited() {
        OrderRes orderRes = new OrderRes();
        orderRes.setId(ORDER_ID);
        orderRes.setOrderState(OrderEnum.State.WAIT_DELIVER);
        orderRes.setExtColumn2(31L);
        givenRelation(List.of(CciActivityEnum.RefundFlag.NO_REFUND_ONLY));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> domain().refundCreate(command(RefundEnum.RefundType.MONEY), orderRes));

        assertEquals("该订单参与的活动不支持仅退款", ex.getMessage());
        verify(orderRepository, never()).skuRefundResList(anyString(), any());
    }

    @Test
    @DisplayName("② 关联表含 NO_RETURN_REFUND: 退货退款被拦截")
    void shouldRejectReturnRefundWhenLimited() {
        OrderRes orderRes = new OrderRes();
        orderRes.setId(ORDER_ID);
        orderRes.setOrderState(OrderEnum.State.WAIT_DELIVER);
        orderRes.setExtColumn2(31L);
        givenRelation(List.of(CciActivityEnum.RefundFlag.NO_REFUND_ONLY,
                CciActivityEnum.RefundFlag.NO_RETURN_REFUND));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> domain().refundCreate(command(RefundEnum.RefundType.MONEY_GOODS), orderRes));

        assertEquals("该订单参与的活动不支持退货退款", ex.getMessage());
        verify(orderRepository, never()).skuRefundResList(anyString(), any());
    }

    @Test
    @DisplayName("③ 类型不匹配放行: 仅限制仅退款时退货退款不被拦截")
    void shouldPassWhenLimitNotMatchRefundType() {
        OrderRes orderRes = new OrderRes();
        orderRes.setId(ORDER_ID);
        orderRes.setOrderState(OrderEnum.State.WAIT_DELIVER);
        orderRes.setOrderNo("O202611250000000004");
        orderRes.setExtColumn2(31L);
        givenRelation(List.of(CciActivityEnum.RefundFlag.NO_REFUND_ONLY));

        //拦截放行后进入后续链路(查 SKU 售后信息), 后续 mock 链路空数据不关注具体异常
        assertThrows(Exception.class,
                () -> domain().refundCreate(command(RefundEnum.RefundType.MONEY_GOODS), orderRes));

        verify(orderRepository).skuRefundResList(anyString(), any());
    }

    @Test
    @DisplayName("④ 普通单(无关联记录): 既有订单状态校验次序不受影响")
    void shouldKeepStateCheckOrderWhenRefundLimitNull() {
        OrderRes orderRes = new OrderRes();
        orderRes.setId(ORDER_ID);
        orderRes.setOrderState(OrderEnum.State.SUCCESS);
        when(cciActivityApi.listOrderActivity(List.of(ORDER_ID))).thenReturn(List.of());

        assertThrows(BusinessException.class,
                () -> domain().refundCreate(command(RefundEnum.RefundType.MONEY), orderRes));

        verify(orderRepository, never()).skuRefundResList(anyString(), any());
    }

    /**
     * mock 关联表售后限制项
     *
     * @param refundLimitList 售后限制项集合
     */
    private void givenRelation(List<CciActivityEnum.RefundFlag> refundLimitList) {
        CciOrderActivityDTO relation = new CciOrderActivityDTO();
        relation.setOrderId(ORDER_ID);
        relation.setRefundLimitList(refundLimitList);
        when(cciActivityApi.listOrderActivity(anyList())).thenReturn(List.of(relation));
    }

    /**
     * 构造售后发起命令
     *
     * @param refundType 售后类型
     * @return 售后命令
     */
    private RefundCommand command(RefundEnum.RefundType refundType) {
        RefundCommand command = new RefundCommand();
        command.setRefundType(refundType);
        command.setOrderNo("O202611250000000004");
        return command;
    }
}
