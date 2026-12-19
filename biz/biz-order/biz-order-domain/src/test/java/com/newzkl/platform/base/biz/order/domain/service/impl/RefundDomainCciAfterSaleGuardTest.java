package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundOperationRecordRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.ext.OrderBizExt;
import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * CCI 活动订单售后类型拦截测试
 *
 * <p>覆盖订单业务扩展点售后挂点: 扩展点在位时全单透传挂点(自守卫在插件), 挂点抛业务异常拦截且不查询 SKU 售后信息,
 * 扩展点放行进入既有链路, 普通单不影响既有状态校验次序;
 * 活动业务语义断言在 plugin-activity CciOrderBizExtTest</p>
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
    private ChannelApi channelApi;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private OrderBizExt orderBizExt;
    @Mock
    private DictApi dictApi;
    @Mock
    private RefundOperationRecordRepository refundOperationRecordRepository;

    /**
     * 构造被测领域服务(与存量测试同参构造)
     */
    private RefundDomainImpl domain() {
        RefundDomainImpl domain = new RefundDomainImpl(refundRepository, orderRepository, accountApi, goodsApi,
                supplierApi, channelApi, localMessageApi, dictApi, refundOperationRecordRepository);
        ReflectionTestUtils.setField(domain, "orderBizExtList", List.of(orderBizExt));
        return domain;
    }

    @Test
    @DisplayName("① 扩展点拦截仅退款: 拒绝且不查询 SKU 售后信息")
    void shouldRejectRefundOnlyWhenExtIntercepts() {
        OrderRes orderRes = new OrderRes();
        orderRes.setId(ORDER_ID);
        orderRes.setOrderState(OrderEnum.State.WAIT_DELIVER);
        orderRes.setExtColumn2(31L);
        intercept("该订单参与的活动不支持仅退款");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> domain().refundCreate(command(RefundEnum.RefundType.MONEY), orderRes));

        assertEquals("该订单参与的活动不支持仅退款", ex.getMessage());
        verify(orderRepository, never()).skuRefundResList(anyString(), any());
    }

    @Test
    @DisplayName("② 扩展点拦截退货退款: 拒绝")
    void shouldRejectReturnRefundWhenExtIntercepts() {
        OrderRes orderRes = new OrderRes();
        orderRes.setId(ORDER_ID);
        orderRes.setOrderState(OrderEnum.State.WAIT_DELIVER);
        orderRes.setExtColumn2(31L);
        intercept("该订单参与的活动不支持退货退款");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> domain().refundCreate(command(RefundEnum.RefundType.MONEY_GOODS), orderRes));

        assertEquals("该订单参与的活动不支持退货退款", ex.getMessage());
        verify(orderRepository, never()).skuRefundResList(anyString(), any());
    }

    @Test
    @DisplayName("③ 扩展点放行: 进入后续链路(查 SKU 售后信息)")
    void shouldContinueWhenExtPasses() {
        OrderRes orderRes = new OrderRes();
        orderRes.setId(ORDER_ID);
        orderRes.setOrderState(OrderEnum.State.WAIT_DELIVER);
        orderRes.setOrderNo("O202611250000000004");
        orderRes.setExtColumn2(31L);

        //拦截放行后进入后续链路(查 SKU 售后信息), 后续 mock 链路空数据不关注具体异常
        assertThrows(Exception.class,
                () -> domain().refundCreate(command(RefundEnum.RefundType.MONEY_GOODS), orderRes));

        verify(orderRepository).skuRefundResList(anyString(), any());
    }

    @Test
    @DisplayName("④ 普通单: 既有订单状态校验次序不受影响")
    void shouldKeepStateCheckOrderWhenNormalOrder() {
        OrderRes orderRes = new OrderRes();
        orderRes.setId(ORDER_ID);
        orderRes.setOrderState(OrderEnum.State.SUCCESS);

        assertThrows(BusinessException.class,
                () -> domain().refundCreate(command(RefundEnum.RefundType.MONEY), orderRes));

        verify(orderRepository, never()).skuRefundResList(anyString(), any());
    }

    /**
     * 配置扩展点售后挂点抛业务异常
     *
     * @param message 拦截文案 (活动插件判定)
     */
    private void intercept(String message) {
        doThrow(new BusinessException(BaseErrorCode.CUSTOM, message))
                .when(orderBizExt).preRefundCheck(any(), any());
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
