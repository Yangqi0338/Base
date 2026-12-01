package com.newzkl.platform.base.biz.order.application.service.impl;

import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.CciActivityApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.domain.service.ShipAddressDomain;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckQuery;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckRes;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciOrderActivityBindDTO;
import com.newzkl.platform.base.biz.order.model.req.CommitMemberOrderCommand;
import com.newzkl.platform.base.biz.order.model.req.MemberOrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderItemCommand;
import com.newzkl.platform.base.biz.order.model.res.OrderCreateRes;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.facade.HuiFuPurseInfo;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * CCI 分销活动下单校验测试
 *
 * <p>覆盖预下单校验矩阵(普通单零影响/活动不可用/商品不在活动/快照回填)与提交预支付单时活动二次校验</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("CCI 分销活动下单校验")
class CommitOrderCciActivityTest {

    /** 活动ID */
    private static final Long ACTIVITY_ID = 3001L;
    /** SPU_ID */
    private static final Long SPU_ID = 5001L;
    /** 铺货行ID (store_goods 主键, 订单商品 storeGoodsId) */
    private static final Long STORE_GOODS_ID = 1L;
    /** 铺货 goods_id (store_goods.goods_id, 与活动商品落库 goodsId 同源) */
    private static final Long GOODS_ID = 9101L;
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
    private PayApi orderPayApi;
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
    private CciActivityApi cciActivityApi;

    @InjectMocks
    private CommitOrderImpl commitOrder;

    @Test
    @DisplayName("① 普通单(activityId 空): 不触发活动校验, 零影响")
    void shouldSkipActivityCheckWhenActivityIdNull() {
        givenGoodsCheckPassed();
        OrderRes orderRes = new OrderRes();
        OrderCreateRes orderCreateRes = new OrderCreateRes();
        orderCreateRes.setOrderAgg(orderRes);
        when(orderDomain.createOrder(any(), any())).thenReturn(orderCreateRes);
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            commitOrder.doMemberPrePayOrder(command(null), memberCommand());
        }

        verify(cciActivityApi, never()).checkAndSnapshot(any());
        verify(orderDomain).savePrePayOrder(any(), any());
    }

    @Test
    @DisplayName("② 活动不可用: 拒绝且不生成订单")
    void shouldRejectWhenActivityUnusable() {
        givenGoodsCheckPassed();
        givenSnapshot(false, List.of(SPU_ID));
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> commitOrder.doMemberPrePayOrder(command(ACTIVITY_ID), memberCommand()));

            assertEquals("CCI分销活动不可用或已结束", ex.getMessage());
        }
        verify(orderDomain, never()).createOrder(any(), any());
    }

    @Test
    @DisplayName("③ 铺货商品不在活动内: 拒绝且不生成订单")
    void shouldRejectWhenStoreGoodsNotInActivity() {
        givenGoodsCheckPassed();
        givenSnapshot(true, List.of(9999L));
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> commitOrder.doMemberPrePayOrder(command(ACTIVITY_ID), memberCommand()));

            assertEquals("部分商品不在CCI分销活动内", ex.getMessage());
        }
        verify(orderDomain, never()).createOrder(any(), any());
    }

    @Test
    @DisplayName("④ 校验通过: 铺货行换码 goods_id 送验, 快照回填订单聚合(结算节点+售后限制项落库, 节点空按 PAY_FINISH 兜底)")
    void shouldFillSnapshotWhenCheckPassed() {
        givenGoodsCheckPassed();
        givenSnapshot(true, List.of(GOODS_ID));
        OrderRes orderRes = new OrderRes();
        OrderCreateRes orderCreateRes = new OrderCreateRes();
        orderCreateRes.setOrderAgg(orderRes);
        when(orderDomain.createOrder(any(), any())).thenReturn(orderCreateRes);
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            commitOrder.doMemberPrePayOrder(command(ACTIVITY_ID), memberCommand());
        }

        ArgumentCaptor<CciActivityCheckQuery> queryCaptor = ArgumentCaptor.forClass(CciActivityCheckQuery.class);
        verify(cciActivityApi).checkAndSnapshot(queryCaptor.capture());
        assertEquals(List.of(GOODS_ID), queryCaptor.getValue().getGoodsIdList());
        assertEquals(ACTIVITY_ID, orderRes.getActivityId());
        assertEquals("ACT20261125001", orderRes.getActivityNo());
        // 快照结算节点/售后限制项暂存预下单缓存 (OrderCreateRes), 落库后绑定关联表, 不再落订单列
        assertEquals(CciActivityEnum.SettleNode.PAY_FINISH, orderCreateRes.getSettleNode());
        assertEquals(List.of(CciActivityEnum.RefundFlag.NO_CANCEL), orderCreateRes.getRefundLimitList());
        verify(orderDomain).savePrePayOrder(any(), any());
    }

    @Test
    @DisplayName("④a 铺货行换不出 goods_id (行缺失或 goods_id 空): 拒绝且不生成订单")
    void shouldRejectWhenStoreGoodsIdNotResolvable() {
        givenGoodsCheckPassed();
        StoreGoodsDetailRpcVO row = new StoreGoodsDetailRpcVO();
        row.setGoodsId(null);
        when(goodsApi.storeGoodsByIds(anyList())).thenReturn(List.of(row));
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            BusinessException ex = assertThrows(BusinessException.class,
                    () -> commitOrder.doMemberPrePayOrder(command(ACTIVITY_ID), memberCommand()));

            assertEquals("部分商品不在CCI分销活动内", ex.getMessage());
        }
        verify(cciActivityApi, never()).checkAndSnapshot(any());
        verify(orderDomain, never()).createOrder(any(), any());
    }

    @Test
    @DisplayName("⑤ 活动配置售后限制: 限制项原样落订单快照")
    void shouldFillRefundLimitListWhenRestricted() {
        givenGoodsCheckPassed();
        CciActivityCheckRes snapshot = new CciActivityCheckRes();
        snapshot.setUsable(true);
        snapshot.setActivityId(ACTIVITY_ID);
        snapshot.setSettleNode(CciActivityEnum.SettleNode.TRADE_FINISH);
        snapshot.setRefundLimitList(List.of(CciActivityEnum.RefundFlag.NO_REFUND_ONLY,
                CciActivityEnum.RefundFlag.NO_EXCHANGE, CciActivityEnum.RefundFlag.NO_RETURN_REFUND));
        snapshot.setValidGoodsIds(List.of(GOODS_ID));
        when(cciActivityApi.checkAndSnapshot(any(CciActivityCheckQuery.class))).thenReturn(snapshot);
        OrderRes orderRes = new OrderRes();
        OrderCreateRes orderCreateRes = new OrderCreateRes();
        orderCreateRes.setOrderAgg(orderRes);
        when(orderDomain.createOrder(any(), any())).thenReturn(orderCreateRes);
        try (MockedStatic<SecurityUtils> security = mockSecurity()) {
            commitOrder.doMemberPrePayOrder(command(ACTIVITY_ID), memberCommand());
        }

        assertEquals(CciActivityEnum.SettleNode.TRADE_FINISH, orderCreateRes.getSettleNode());
        assertEquals(List.of(CciActivityEnum.RefundFlag.NO_REFUND_ONLY, CciActivityEnum.RefundFlag.NO_EXCHANGE,
                CciActivityEnum.RefundFlag.NO_RETURN_REFUND), orderCreateRes.getRefundLimitList());
    }

    @Test
    @DisplayName("⑥ 提交预支付单: 活动已失效则拒绝且不落库")
    void shouldRejectCommitWhenActivityExpired() {
        OrderRes orderRes = new OrderRes();
        orderRes.setActivityId(ACTIVITY_ID);
        orderRes.setOrderNo("O202611250000000001");
        OrderCreateRes orderCreateRes = new OrderCreateRes();
        orderCreateRes.setOrderAgg(orderRes);
        when(orderDomain.getPrePayOrder(any())).thenReturn(orderCreateRes);
        CciActivityCheckRes snapshot = new CciActivityCheckRes();
        snapshot.setUsable(false);
        when(cciActivityApi.checkAndSnapshot(any(CciActivityCheckQuery.class))).thenReturn(snapshot);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> commitOrder.commitMemberPrePayOrder(commitCommand()));

        assertEquals("CCI分销活动不可用或已结束, 订单无法提交", ex.getMessage());
        verify(orderDomain, never()).orderAggCreate(any());
    }

    @Test
    @DisplayName("⑦ 提交预支付单: 普通单跳过活动二次校验直接落库, 不绑定关联数据")
    void shouldCommitWhenNormalOrder() {
        OrderRes orderRes = new OrderRes();
        orderRes.setOrderNo("O202611250000000002");
        OrderCreateRes orderCreateRes = new OrderCreateRes();
        orderCreateRes.setOrderAgg(orderRes);
        when(orderDomain.getPrePayOrder(any())).thenReturn(orderCreateRes);

        commitOrder.commitMemberPrePayOrder(commitCommand());

        verify(cciActivityApi, never()).checkAndSnapshot(any());
        verify(cciActivityApi, never()).bindOrderActivity(any());
        verify(orderDomain).orderAggCreate(orderRes);
        verify(orderRepository).delPrePayOrder(any());
    }

    @Test
    @DisplayName("⑧ 活动单提交: 落库后绑定关联数据 (orderId/activityId/结算节点/售后限制项随单绑定)")
    void shouldBindRelationWhenActivityOrderCommit() {
        OrderRes orderRes = new OrderRes();
        orderRes.setId(88001L);
        orderRes.setOrderNo("O202611250000000005");
        orderRes.setActivityId(ACTIVITY_ID);
        OrderCreateRes orderCreateRes = new OrderCreateRes();
        orderCreateRes.setOrderAgg(orderRes);
        orderCreateRes.setSettleNode(CciActivityEnum.SettleNode.TRADE_FINISH);
        orderCreateRes.setRefundLimitList(List.of(CciActivityEnum.RefundFlag.NO_RETURN_REFUND));
        when(orderDomain.getPrePayOrder(any())).thenReturn(orderCreateRes);
        CciActivityCheckRes snapshot = new CciActivityCheckRes();
        snapshot.setUsable(true);
        when(cciActivityApi.checkAndSnapshot(any(CciActivityCheckQuery.class))).thenReturn(snapshot);

        commitOrder.commitMemberPrePayOrder(commitCommand());

        verify(orderDomain).orderAggCreate(orderRes);
        ArgumentCaptor<CciOrderActivityBindDTO> bindCaptor = ArgumentCaptor.forClass(CciOrderActivityBindDTO.class);
        verify(cciActivityApi).bindOrderActivity(bindCaptor.capture());
        assertEquals(88001L, bindCaptor.getValue().getOrderId());
        assertEquals(ACTIVITY_ID, bindCaptor.getValue().getActivityId());
        assertEquals(CciActivityEnum.SettleNode.TRADE_FINISH, bindCaptor.getValue().getSettleNode());
        assertEquals(List.of(CciActivityEnum.RefundFlag.NO_RETURN_REFUND), bindCaptor.getValue().getRefundLimitList());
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
        goods.setSpuId(SPU_ID);
        goods.setStoreId(STORE_ID);
        goods.setChannelId(10L);
        checkData.setGoodsInfo(List.of(goods));
        when(goodsApi.orderCheck(any(), anyList())).thenReturn(PlatformResult.success(checkData));
        // 铺货行主键换码 goods_id (活动商品圈品口径)
        StoreGoodsDetailRpcVO row = new StoreGoodsDetailRpcVO();
        row.setGoodsId(GOODS_ID);
        when(goodsApi.storeGoodsByIds(anyList())).thenReturn(List.of(row));
    }

    /**
     * mock 活动校验结果
     *
     * @param usable        是否可用
     * @param validGoodsIds 活动内有效商品 goods_id 集
     */
    private void givenSnapshot(boolean usable, List<Long> validGoodsIds) {
        CciActivityCheckRes snapshot = new CciActivityCheckRes();
        snapshot.setUsable(usable);
        snapshot.setActivityId(ACTIVITY_ID);
        snapshot.setActivityNo("ACT20261125001");
        snapshot.setRefundLimitList(List.of(CciActivityEnum.RefundFlag.NO_CANCEL));
        snapshot.setValidGoodsIds(validGoodsIds);
        when(cciActivityApi.checkAndSnapshot(any(CciActivityCheckQuery.class))).thenReturn(snapshot);
    }

    /**
     * mock 登录上下文并捕获业务异常文案
     */
    private MockedStatic<SecurityUtils> mockSecurity() {
        MockedStatic<SecurityUtils> security = org.mockito.Mockito.mockStatic(SecurityUtils.class);
        security.when(SecurityUtils::getAccountId).thenReturn(ACCOUNT_ID);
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
        command.setOrderType(OrderEnum.OrderType.MEMBER);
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
