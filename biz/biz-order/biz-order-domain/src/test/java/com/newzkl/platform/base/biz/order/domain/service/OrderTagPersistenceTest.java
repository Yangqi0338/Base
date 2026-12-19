package com.newzkl.platform.base.biz.order.domain.service;

import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsTagApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.service.impl.OrderDomainImpl;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderSpuInfo;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import com.newzkl.platform.base.common.ddd.model.vo.SpuTagsVO;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderTagPersistenceTest {
    @Test
    void formalSaveCapturesBeforeBothWritesAndWriteFailureRollsBackThroughSpring() {
        OrderRepository repository = mock(OrderRepository.class);
        GoodsTagApi api = mock(GoodsTagApi.class);
        when(api.capture(List.of(8L))).thenReturn(List.of(new SpuTagsVO(8L, List.of())));
        OrderDomainImpl target = new OrderDomainImpl(repository, null, null, null, null, null, null, null, null, null, null);
        ReflectionTestUtils.setField(target, "orderTagDomain", new OrderTagDomain(api));
        PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
        TransactionStatus status = mock(TransactionStatus.class);
        when(transactions.getTransaction(any())).thenReturn(status);
        ProxyFactory factory = new ProxyFactory(target);
        factory.addAdvice(new TransactionInterceptor(transactions, new AnnotationTransactionAttributeSource()));
        OrderDomain domain = (OrderDomain) factory.getProxy();
        OrderSpuInfo info = new OrderSpuInfo();
        info.setId("8");
        SkuOrderVO sku = new SkuOrderVO();
        sku.setSpuId(8L);
        sku.setSpuInfo(info);
        OrderRes order = new OrderRes();
        order.setSpuInfoList(List.of(info));
        order.setSkuOrderList(List.of(sku));
        doThrow(new IllegalStateException("injected sku persistence failure")).when(repository).skuOrderSave(any());
        assertThrows(IllegalStateException.class, () -> domain.orderAggCreate(order));
        InOrder calls = inOrder(api, repository, transactions);
        calls.verify(api).capture(List.of(8L));
        calls.verify(repository).orderSave(any());
        calls.verify(repository).skuOrderSave(any());
        calls.verify(transactions).rollback(status);
        verify(transactions, never()).commit(any());
    }

    @Test
    void laterSaveKeepsExistingTagsAndDoesNotCaptureAgain() {
        OrderRepository repository = mock(OrderRepository.class);
        GoodsTagApi api = mock(GoodsTagApi.class);
        when(api.capture(any())).thenThrow(new IllegalStateException("should not be called"));
        OrderDomainImpl target = new OrderDomainImpl(repository, null, null, null, null, null, null, null, null, null, null);
        ReflectionTestUtils.setField(target, "orderTagDomain", new OrderTagDomain(api));
        DisplayTagVO delivery = new DisplayTagVO("DELIVERY_TIME", 2);
        OrderSpuInfo info = new OrderSpuInfo();
        info.setId("8");
        info.setTags(List.of(delivery));
        OrderRes order = new OrderRes();
        order.setSpuInfoList(List.of(info));
        order.setSkuOrderList(List.of());

        target.orderAggSave(order);

        assertEquals(List.of(delivery), info.getTags());
        verify(api, never()).capture(any());
        verify(repository).orderSave(any());
    }
}
