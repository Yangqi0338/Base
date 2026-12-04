package com.newzkl.platform.base.biz.order.application.service.impl;

import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.ext.OrderBizExt;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.domain.service.ShipAddressDomain;
import com.newzkl.platform.base.biz.order.model.req.CommitMemberOrderCommand;
import com.newzkl.platform.base.biz.order.model.req.MemberOrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderItemCommand;
import com.newzkl.platform.base.biz.order.model.res.OrderCreateRes;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.facade.HuiFuPurseInfo;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 订单业务扩展点创建挂点链测试
 *
 * <p>覆盖 Base 侧通用挂点契约: 扩展点缺席时 activityId 原样放行(插件缺席降级), 扩展点在位时
 * 预下单前置校验(activityId 门控 + 铺货行换码送验 + 先于订单生成); 活动业务语义断言在
 * plugin-activity CciOrderBizExtTest, 关联绑定走支付成功事件 (CciCommissionDomain)</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("订单业务扩展点创建挂点链")
class CommitOrderBizExtChainTest {

    /** 活动ID */
    private static final Long ACTIVITY_ID = 3001L;
    /** 铺货行ID (store_goods 主键, 订单商品 storeGoodsId) */
    private static final Long STORE_GOODS_ID = 1L;
    /** 账号ID */
    private static final Long ACCOUNT_ID = 99L;
    /** 门店ID */
    private static final Long STORE_ID = 1L;

    @Mock
    private OrderDomain orderDomain;
    @Mock
    private OrderService orderService;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private QueryService queryService;
    @Mock
    private PurseApi accountPurseApi;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ShipAddressDomain shipAddressDomain;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private OrderBizExt orderCreateExt;

    private CommitOrderImpl commitOrder;

    @BeforeEach
    void setUp() {
        commitOrder = new CommitOrderImpl(orderDomain, orderService, goodsApi, queryService, accountPurseApi,
                orderRepository, shipAddressDomain, localMessageApi, List.of(orderCreateExt));
    }

    @Test
    @DisplayName("① 扩展点缺席(空集): activityId 非空也原样放行, 正常生成并缓存预下单")
    void shouldPassThroughWhenNoExt() {
        givenGoodsCheckPassed();
        commitOrder = new CommitOrderImpl(orderDomain, orderService, goodsApi, queryService, accountPurseApi,
                orderRepository, shipAddressDomain, localMessageApi, List.of());
        OrderCreateRes orderCreateRes = new OrderCreateRes();
        orderCreateRes.setOrderAgg(new OrderRes());
        when(orderDomain.createOrder(any(), any())).thenReturn(orderCreateRes);
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            OrderCreateRes res = commitOrder.doMemberPrePayOrder(command(ACTIVITY_ID), memberCommand());
            assertEquals(ACTIVITY_ID, res.getActivityId());
        }
        verify(orderDomain).savePrePayOrder(any(), any());
    }

    @Test
    @DisplayName("② 扩展点在位: 建单无条件过挂点 (普通单自守卫在插件), 挂点先于订单生成")
    void shouldInvokeExtOnCreate() {
        givenGoodsCheckPassed();
        OrderCreateRes orderCreateRes = new OrderCreateRes();
        orderCreateRes.setOrderAgg(new OrderRes());
        when(orderDomain.createOrder(any(), any())).thenReturn(orderCreateRes);
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            commitOrder.doMemberPrePayOrder(command(ACTIVITY_ID), memberCommand());
        }

        verify(orderCreateExt).preCreateCheck(any(OrderCreateCommand.class));
        InOrder inOrder = inOrder(orderCreateExt, orderDomain);
        inOrder.verify(orderCreateExt).preCreateCheck(any(OrderCreateCommand.class));
        inOrder.verify(orderDomain).createOrder(any(), any());
        verify(orderDomain).savePrePayOrder(any(), any());
    }

    @Test
    @DisplayName("④ 普通单提交: 扩展点不再参与提交链 (绑定挪支付成功事件)")
    void shouldCommitWithoutExtOnSubmit() {
        OrderRes orderRes = new OrderRes();
        orderRes.setId(88001L);
        orderRes.setOrderNo("O202612010000000001");
        OrderCreateRes orderCreateRes = new OrderCreateRes();
        orderCreateRes.setOrderAgg(orderRes);
        when(orderDomain.getPrePayOrder(any())).thenReturn(orderCreateRes);

        commitOrder.commitMemberPrePayOrder(commitCommand());

        verify(orderDomain).orderAggCreate(orderRes);
        verify(orderRepository).delPrePayOrder(any());
        verify(orderCreateExt, never()).preCreateCheck(any());
    }

    @Test
    @DisplayName("⑤ 多实现并存: 建单挂点按注入顺序全部执行")
    void shouldInvokeAllExtsInOrder() {
        givenGoodsCheckPassed();
        OrderCreateRes orderCreateRes = new OrderCreateRes();
        orderCreateRes.setOrderAgg(new OrderRes());
        when(orderDomain.createOrder(any(), any())).thenReturn(orderCreateRes);
        OrderBizExt secondExt = mock(OrderBizExt.class);
        commitOrder = new CommitOrderImpl(orderDomain, orderService, goodsApi, queryService, accountPurseApi,
                orderRepository, shipAddressDomain, localMessageApi, List.of(orderCreateExt, secondExt));
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            commitOrder.doMemberPrePayOrder(command(ACTIVITY_ID), memberCommand());
        }

        InOrder inOrder = inOrder(orderCreateExt, secondExt);
        inOrder.verify(orderCreateExt).preCreateCheck(any(OrderCreateCommand.class));
        inOrder.verify(secondExt).preCreateCheck(any(OrderCreateCommand.class));
    }

    @Test
    @DisplayName("⑥ 多实现任一拦截: 订单不生成")
    void shouldBlockCreateWhenAnyExtThrows() {
        givenGoodsCheckPassed();
        OrderBizExt secondExt = mock(OrderBizExt.class);
        doThrow(new BusinessException(1, "拦截"))
                .when(secondExt).preCreateCheck(any(OrderCreateCommand.class));
        commitOrder = new CommitOrderImpl(orderDomain, orderService, goodsApi, queryService, accountPurseApi,
                orderRepository, shipAddressDomain, localMessageApi, List.of(orderCreateExt, secondExt));
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            assertThrows(BusinessException.class,
                    () -> commitOrder.doMemberPrePayOrder(command(ACTIVITY_ID), memberCommand()));
        }

        verify(orderDomain, never()).createOrder(any(), any());
        verify(orderDomain, never()).savePrePayOrder(any(), any());
    }

    @Test
    @DisplayName("⑦ 预下单回显: 业务来源原样返回")
    void shouldEchoBizSourceOnPrePay() {
        givenGoodsCheckPassed();
        OrderCreateRes orderCreateRes = new OrderCreateRes();
        orderCreateRes.setOrderAgg(new OrderRes());
        when(orderDomain.createOrder(any(), any())).thenReturn(orderCreateRes);
        OrderCreateCommand command = command(ACTIVITY_ID);
        command.setBizType("appmarket:activity");
        command.setBizParam("{\"appId\":123}");
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            OrderCreateRes res = commitOrder.doMemberPrePayOrder(command, memberCommand());
            assertEquals("appmarket:activity", res.getBizType(), "预下单结果应回显业务类型");
            assertEquals("{\"appId\":123}", res.getBizParam(), "预下单结果应回显业务参数");
        }
    }

    @Test
    @DisplayName("⑧ 重新下单: 沿用原单业务来源")
    void shouldCarryBizSourceOnReorder() {
        givenGoodsCheckPassed();
        OrderRes original = new OrderRes();
        original.setOrderType(OrderEnum.OrderType.MEMBER);
        original.setChannelId(10L);
        original.setBizType("appmarket:activity");
        original.setBizParam("{\"appId\":123}");
        SkuOrderVO skuOrder = new SkuOrderVO();
        skuOrder.setSkuId(2L);
        skuOrder.setCount(1);
        original.setSkuOrderList(List.of(skuOrder));
        when(queryService.orderAggVO(anyString())).thenReturn(original);
        when(goodsApi.selectBySkuId(any(), any(), any())).thenReturn(STORE_GOODS_ID);
        OrderCreateRes orderCreateRes = new OrderCreateRes();
        orderCreateRes.setOrderAgg(new OrderRes());
        when(orderDomain.createOrder(any(), any())).thenReturn(orderCreateRes);

        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            commitOrder.createOrderAgain(List.of("O202612010000000001"));
        }

        ArgumentCaptor<OrderCreateCommand> captor = ArgumentCaptor.forClass(OrderCreateCommand.class);
        verify(orderDomain).createOrder(any(), captor.capture());
        assertEquals("appmarket:activity", captor.getValue().getBizType(), "重新下单应沿用业务类型");
        assertEquals("{\"appId\":123}", captor.getValue().getBizParam(), "重新下单应沿用业务参数");
    }

    /**
     * mock 商品校验通过(汇付账户/收货/商品校验链路)
     */
    private void givenGoodsCheckPassed() {
        HuiFuPurseInfo huiFuPurseInfo = new HuiFuPurseInfo();
        huiFuPurseInfo.setHuifuId("HU123");
        when(accountPurseApi.queryHuiFuPurse(any())).thenReturn(huiFuPurseInfo);
        OrderGoodsCheckV2Res checkData = new OrderGoodsCheckV2Res();
        StoreGoodsDetailRpcVO goods = new StoreGoodsDetailRpcVO();
        goods.setSpuId(5001L);
        goods.setStoreId(STORE_ID);
        goods.setChannelId(10L);
        checkData.setGoodsInfo(List.of(goods));
        when(goodsApi.orderCheck(any(), anyList())).thenReturn(PlatformResult.success(checkData));
    }

    /**
     * mock 登录上下文
     */
    private MockedStatic<SecurityUtils> mockSecurity() {
        MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class);
        security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);
        security.when(SecurityUtils::getUsername).thenReturn("tester");
        security.when(SecurityUtils::getInfo).thenReturn(new AccountInfo());
        return security;
    }

    /**
     * 构造建单命令(收货地址置空走默认分支)
     *
     * @param activityId 活动ID, 可空
     * @return 建单命令
     */
    private OrderCreateCommand command(Long activityId) {
        OrderCreateCommand command = new OrderCreateCommand();
        command.setOrderType(com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum.OrderType.MEMBER);
        command.setActivityId(activityId);
        OrderItemCommand item = new OrderItemCommand();
        item.setStoreGoodsId(STORE_GOODS_ID);
        item.setSkuId(2L);
        item.setCount(1);
        command.setOrderGoodsList(List.of(item));
        return command;
    }

    /**
     * 构造会员预下单命令
     */
    private MemberOrderCreateCommand memberCommand() {
        return new MemberOrderCreateCommand(STORE_ID, ACCOUNT_ID);
    }

    /**
     * 构造提交预支付单命令
     */
    private CommitMemberOrderCommand commitCommand() {
        CommitMemberOrderCommand command = new CommitMemberOrderCommand();
        command.setStoreId(STORE_ID);
        command.setAccountId(ACCOUNT_ID);
        return command;
    }
}
