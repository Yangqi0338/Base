package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.order.domain.ext.OrderBizExt;
import com.newzkl.platform.base.biz.order.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundOperationRecordRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuRefundDTO;
import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.biz.order.model.req.RefundItemCommand;
import com.newzkl.platform.base.biz.order.model.vo.OrderAmountVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderSpuInfo;
import com.newzkl.platform.base.biz.order.model.vo.RefundItemVO;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefundDomainRefundStateTest {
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

    private RefundDomainImpl domain() {
        RefundDomainImpl domain = new RefundDomainImpl(refundRepository, orderRepository, accountApi, goodsApi,
                supplierApi, channelApi, localMessageApi, dictApi, refundOperationRecordRepository);
        ReflectionTestUtils.setField(domain, "orderBizExtList", List.of(orderBizExt));
        return domain;
    }

    @Test
    void closingRefundPublishesCloseState() {
        RefundDTO refund = refund();
        when(refundRepository.refund(9L)).thenReturn(refund);
        when(refundRepository.updateState(9L, RefundEnum.State.CHANNEL_WAIT, RefundEnum.State.CLOSE)).thenReturn(1);

        domain().updateState(9L, RefundEnum.State.CHANNEL_WAIT, RefundEnum.State.CLOSE);

        ArgumentCaptor<RefundDTO> captor = ArgumentCaptor.forClass(RefundDTO.class);
        verify(localMessageApi).publishRefundState(captor.capture(), eq(RefundEnum.State.CHANNEL_WAIT),
                eq(RefundEnum.State.CLOSE));
        assertEquals(100L, captor.getValue().getOrderId());
    }

    @Test
    void creatingRefundPublishesCreationEventWithSpuIds() {
        when(orderRepository.skuRefundResList("NO-1", null)).thenReturn(List.of(skuRefund()));
        when(refundRepository.orderRefundResList("NO-1", null)).thenReturn(List.of());
        when(goodsApi.batchQueryStoreInfo(anyList())).thenReturn(List.of());
        when(refundRepository.refundSave(any())).thenReturn(99L);
        when(orderRepository.updateSkuRefundingCount(eq("NO-1"), eq(20L), anyInt())).thenReturn(1);

        domain().refundCreate(refundCommand(), order());

        ArgumentCaptor<RefundDTO> captor = ArgumentCaptor.forClass(RefundDTO.class);
        verify(localMessageApi).publishRefundState(captor.capture(), isNull(), eq(RefundEnum.State.CHANNEL_WAIT));
        assertEquals(100L, captor.getValue().getOrderId());
        assertEquals(List.of(10L), captor.getValue().getItem().stream().map(RefundItemVO::getSpuId).toList());
    }

    @Test
    void nonCloseTransitionPublishesState() {
        RefundDTO refund = refund();
        when(refundRepository.refund(9L)).thenReturn(refund);
        when(refundRepository.updateState(9L, RefundEnum.State.CHANNEL_WAIT,
                RefundEnum.State.MONEY_ING)).thenReturn(1);

        domain().updateState(9L, RefundEnum.State.CHANNEL_WAIT, RefundEnum.State.MONEY_ING);

        verify(localMessageApi).publishRefundState(refund, RefundEnum.State.CHANNEL_WAIT,
                RefundEnum.State.MONEY_ING);
    }

    private RefundCommand refundCommand() {
        RefundCommand command = new RefundCommand();
        command.setRefundType(RefundEnum.RefundType.MONEY);
        command.setOrderNo("NO-1");
        command.setIdentity(AccountEnum.Identity.MEMBER);
        RefundItemCommand item = new RefundItemCommand();
        item.setSkuId(20L);
        command.setRefundItemCommandList(List.of(item));
        return command;
    }

    private OrderRes order() {
        OrderSpuInfo spu = new OrderSpuInfo();
        spu.setChannelType(SpuEnum.ChannelType.SELECTION);
        SkuOrderVO skuOrder = new SkuOrderVO();
        skuOrder.setSpuId(10L);
        skuOrder.setSkuId(20L);
        skuOrder.setCount(1);
        skuOrder.setSpuInfo(spu);
        OrderRes order = new OrderRes();
        order.setId(100L);
        order.setOrderNo("NO-1");
        order.setOrderState(OrderEnum.State.SENDING);
        order.setOrderType(OrderEnum.OrderType.CHANNEL);
        order.setStoreId(1L);
        order.setMemberId(2L);
        order.setSupplierId(3L);
        order.setChannelId(4L);
        order.setAmount(new OrderAmountVO());
        order.setSpuInfoList(List.of(spu));
        order.setSkuOrderList(List.of(skuOrder));
        return order;
    }

    private SkuRefundDTO skuRefund() {
        SkuRefundDTO skuRefund = new SkuRefundDTO();
        skuRefund.setSkuId(20L);
        skuRefund.setSpuId(10L);
        skuRefund.setSkuOrderNo("SO-1");
        skuRefund.setSkuOrderState(OrderEnum.State.SENDING);
        skuRefund.setOrderCount(1);
        skuRefund.setRefundingCount(0);
        skuRefund.setRefundedCount(0);
        skuRefund.setDeliverCount(0);
        return skuRefund;
    }

    private RefundDTO refund() {
        RefundDTO refund = new RefundDTO();
        refund.setId(9L);
        refund.setOrderId(100L);
        refund.setOrderNo("NO-100");
        refund.setItem(List.of(item(7L), item(8L), item(7L)));
        return refund;
    }

    private RefundItemVO item(Long spuId) {
        RefundItemVO item = new RefundItemVO();
        item.setSpuId(spuId);
        return item;
    }
}
