package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.freight.FreightDomain;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.res.OrderCreateRes;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ChannelNowServiceFeeRes;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 下单业务来源透传测试
 *
 * <p>覆盖建单命令 bizType/bizParam 的配对与长度校验、合法来源透传订单聚合,
 * 以及任意未识别业务类型按普通单放行</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("下单-业务来源透传")
class OrderDomainBizSourceTest {

    /** 渠道商ID */
    private static final Long CHANNEL_ID = 3L;
    /** SPU ID */
    private static final Long SPU_ID = 10L;
    /** 供应商ID */
    private static final Long SUPPLIER_ID = 20L;
    /** 业务类型 */
    private static final String BIZ_TYPE = "appmarket:activity";
    /** 业务参数 */
    private static final String BIZ_PARAM = "{\"appId\":123}";
    /** 运费(分) */
    private static final long FREIGHT_CENT = 500L;

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ChannelApi channelApi;
    @Mock
    private SupplierApi supplierApi;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private AccountApi accountApi;
    @Mock
    private FreightDomain freightDomain;
    @Mock
    private SettleDomain settleDomain;

    @InjectMocks
    private OrderDomainImpl orderDomain;

    @Test
    @DisplayName("① 仅传参数未传类型: 拦截下单")
    void shouldRejectParamWithoutType() {
        OrderCreateCommand command = command(BIZ_TYPE, BIZ_PARAM);
        command.setBizType(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> createOrder(command));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM), "错误码应为参数错误: " + ex.getCode());
        assertTrue(ex.getMessage().contains("订单业务类型不能为空"), "异常需提示类型必填: " + ex.getMessage());
    }

    @Test
    @DisplayName("② 业务类型超长: 拦截下单")
    void shouldRejectOverlongBizType() {
        OrderCreateCommand command = command("a".repeat(33), BIZ_PARAM);

        BusinessException ex = assertThrows(BusinessException.class, () -> createOrder(command));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM), "错误码应为参数错误: " + ex.getCode());
        assertTrue(ex.getMessage().contains("业务类型超长"), "异常需提示类型超长: " + ex.getMessage());
    }

    @Test
    @DisplayName("③ 业务参数超长: 拦截下单")
    void shouldRejectOverlongBizParam() {
        OrderCreateCommand command = command(BIZ_TYPE, "x".repeat(1025));

        BusinessException ex = assertThrows(BusinessException.class, () -> createOrder(command));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM), "错误码应为参数错误: " + ex.getCode());
        assertTrue(ex.getMessage().contains("业务参数超长"), "异常需提示参数超长: " + ex.getMessage());
    }

    @Test
    @DisplayName("④ 合法来源: 透传订单聚合")
    void shouldPropagateSourceToOrderAgg() {
        OrderCreateRes res = createOrder(command(BIZ_TYPE, BIZ_PARAM));

        assertEquals(BIZ_TYPE, res.getOrderAgg().getBizType(), "订单聚合应透传业务类型");
        assertEquals(BIZ_PARAM, res.getOrderAgg().getBizParam(), "订单聚合应透传业务参数");
    }

    @Test
    @DisplayName("⑤ 未识别业务类型: 按普通单放行")
    void shouldPassThroughUnknownBizType() {
        OrderCreateRes res = createOrder(command("other:scene", "any"));

        assertNotNull(res, "未识别业务类型不应拦截下单");
        assertEquals("other:scene", res.getOrderAgg().getBizType(), "订单聚合应透传业务类型");
    }

    @Test
    @DisplayName("下单时按登录会员 ID 获取会员编号并写入订单快照")
    void shouldSnapshotMemberNoForCurrentMember() {
        when(accountApi.ensureMemberNo(1L)).thenReturn("U8K3M2");

        OrderCreateRes res = createOrder(command(null, null));

        verify(accountApi).ensureMemberNo(1L);
        assertEquals("U8K3M2", res.getOrderAgg().getOrderExt().getMemberNo());
    }

    /**
     * 构造铺货商品明细
     *
     * @return 铺货明细
     */
    private StoreGoodsDetailRpcVO goods() {
        StoreGoodsDetailRpcVO goods = new StoreGoodsDetailRpcVO();
        goods.setId(100L);
        goods.setGoodsId(SPU_ID);
        goods.setSpuId(SPU_ID);
        goods.setSkuId(100L);
        goods.setSkuName("测试SKU");
        goods.setStoreId(1L);
        goods.setChannelId(CHANNEL_ID);
        goods.setSupplierId(SUPPLIER_ID);
        goods.setBugNum(1);
        goods.setBuyStartQty(null);
        goods.setUnitPrice(Money.of(9_999L));
        goods.setSkuSupplyPrice(Money.of(1_000L));
        goods.setSupplierPrice(Money.of(900L));
        goods.setSellPrice(Money.of(2_000L));
        return goods;
    }

    /**
     * 构造建单命令
     *
     * @param bizType  业务类型, 可空
     * @param bizParam 业务参数, 可空
     * @return 建单命令
     */
    private OrderCreateCommand command(String bizType, String bizParam) {
        OrderCreateCommand command = new OrderCreateCommand();
        command.setChannelId(CHANNEL_ID);
        command.setBizType(bizType);
        command.setBizParam(bizParam);
        return command;
    }

    /**
     * 执行下单(静音静态安全上下文)
     *
     * @param command 建单命令
     * @return 下单结果
     */
    private OrderCreateRes createOrder(OrderCreateCommand command) {
        when(channelApi.queryNowServiceFee(anyLong())).thenReturn(new ChannelNowServiceFeeRes(CHANNEL_ID, 5.0));
        when(supplierApi.settleOrderType(any())).thenReturn(SettleEnum.Type.RECEIVE);
        when(freightDomain.calculateFreight(any())).thenReturn(Money.of(FREIGHT_CENT));
        when(goodsApi.batchQueryStoreInfo(anyList())).thenReturn(Collections.emptyList());

        OrderGoodsCheckV2Res data = new OrderGoodsCheckV2Res();
        data.setGoodsInfo(List.of(goods()));
        data.setFreightCommands(List.of());
        data.setLocalGoods(Collections.emptyList());
        data.setOutGoods(Collections.emptyList());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(1L);
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            security.when(SecurityUtils::getInfo).thenReturn(new AccountInfo());
            return orderDomain.createOrder(data, command);
        }
    }
}
