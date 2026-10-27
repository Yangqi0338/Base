package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.freight.FreightDomain;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.pallet.FreightCalcCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.res.OrderCreateRes;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ChannelNowServiceFeeRes;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * 下单 SKU 起购数量校验测试
 *
 * <p>覆盖: ① 低于起购拦截 ② 刚好达标放行 ③ 未配置起购放行
 * ④ 同 SKU 多行合计达标放行 ⑤ 同 SKU 多行合计不足拦截</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("下单-SKU起购数量校验")
class OrderBuyStartQtyTest {

    /** 渠道商ID */
    private static final Long CHANNEL_ID = 3L;
    /** SPU ID */
    private static final Long SPU_ID = 10L;
    /** 供应商ID */
    private static final Long SUPPLIER_ID = 20L;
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
    private PayApi balancePayApi;
    @Mock
    private AccountApi accountApi;
    @Mock
    private FreightDomain freightDomain;
    @Mock
    private SettleDomain settleDomain;

    @InjectMocks
    private OrderDomainImpl orderDomain;

    /**
     * 购买数量低于起购数量: 拦截下单并提示起购数量
     */
    @Test
    @DisplayName("① 低于起购数量: 拦截下单")
    void shouldRejectOrderWhenNumLessThanBuyStartQty() {
        StoreGoodsDetailRpcVO goods = goods(100L, 3, 5);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> createOrder(Collections.singletonList(goods), Collections.singletonList(freightCommand())));

        assertTrue(ex.equalsCode(SpuErrorCode.BUY_START_QTY), "错误码应为起购数量不足: " + ex.getCode());
        assertTrue(ex.getMessage().contains("起购数量为5件"), "异常需提示起购数量: " + ex.getMessage());
    }

    /**
     * 购买数量等于起购数量: 放行
     */
    @Test
    @DisplayName("② 等于起购数量: 放行")
    void shouldPassOrderWhenNumEqualsBuyStartQty() {
        StoreGoodsDetailRpcVO goods = goods(100L, 5, 5);

        OrderCreateRes res = createOrder(Collections.singletonList(goods), Collections.singletonList(freightCommand()));

        List<SkuOrderVO> skuOrders = res.getOrderAgg().getSkuOrderList();
        assertEquals(1, skuOrders.size(), "单 SKU 明细");
        assertEquals(5, skuOrders.get(0).getCount(), "数量保持 5");
    }

    /**
     * 未配置起购数量: 视为不限, 放行
     */
    @Test
    @DisplayName("③ 未配置起购数量: 放行")
    void shouldPassOrderWhenBuyStartQtyMissing() {
        StoreGoodsDetailRpcVO goods = goods(100L, 2, null);

        OrderCreateRes res = createOrder(Collections.singletonList(goods), Collections.singletonList(freightCommand()));

        assertEquals(1, res.getOrderAgg().getSkuOrderList().size(), "单 SKU 明细");
    }

    /**
     * 同一 SKU 拆多行且合计达标: 按汇总数量判断, 放行
     */
    @Test
    @DisplayName("④ 同 SKU 多行合计达标: 放行")
    void shouldPassOrderWhenSplitLinesSumReachBuyStartQty() {
        StoreGoodsDetailRpcVO first = goods(100L, 2, 5);
        StoreGoodsDetailRpcVO second = goods(100L, 3, 5);
        List<StoreGoodsDetailRpcVO> goodsInfo = new ArrayList<>();
        goodsInfo.add(first);
        goodsInfo.add(second);

        OrderCreateRes res = createOrder(goodsInfo, Collections.singletonList(freightCommand()));

        assertEquals(2, res.getOrderAgg().getSkuOrderList().size(), "两条明细均保留");
    }

    /**
     * 同一 SKU 拆多行但合计不足: 按汇总数量判断, 拦截
     */
    @Test
    @DisplayName("⑤ 同 SKU 多行合计不足: 拦截下单")
    void shouldRejectOrderWhenSplitLinesSumLessThanBuyStartQty() {
        StoreGoodsDetailRpcVO first = goods(100L, 2, 5);
        StoreGoodsDetailRpcVO second = goods(100L, 2, 5);
        List<StoreGoodsDetailRpcVO> goodsInfo = new ArrayList<>();
        goodsInfo.add(first);
        goodsInfo.add(second);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> createOrder(goodsInfo, Collections.singletonList(freightCommand())));

        assertTrue(ex.equalsCode(SpuErrorCode.BUY_START_QTY), "错误码应为起购数量不足: " + ex.getCode());
        assertTrue(ex.getMessage().contains("当前购买4件"), "提示需为合计数量: " + ex.getMessage());
    }

    /**
     * 构造铺货商品明细
     *
     * @param skuId        SKU ID
     * @param qty          购买数量
     * @param buyStartQty  起购数量, 可空
     * @return 铺货明细
     */
    private StoreGoodsDetailRpcVO goods(Long skuId, Integer qty, Integer buyStartQty) {
        StoreGoodsDetailRpcVO goods = new StoreGoodsDetailRpcVO();
        goods.setId(skuId);
        goods.setGoodsId(SPU_ID);
        goods.setSpuId(SPU_ID);
        goods.setSkuId(skuId);
        goods.setSkuName("测试SKU");
        goods.setStoreId(1L);
        goods.setChannelId(CHANNEL_ID);
        goods.setSupplierId(SUPPLIER_ID);
        goods.setBugNum(qty);
        goods.setBuyStartQty(buyStartQty);
        goods.setUnitPrice(Money.of(9_999L));
        goods.setSkuSupplyPrice(Money.of(1_000L));
        goods.setSupplierPrice(Money.of(900L));
        goods.setSellPrice(Money.of(2_000L));
        return goods;
    }

    /**
     * 构造运费计算命令
     *
     * @return 运费命令
     */
    private FreightCalcCommand freightCommand() {
        FreightCalcCommand command = new FreightCalcCommand();
        command.setSpuId(SPU_ID);
        command.setSupplierId(SUPPLIER_ID);
        return command;
    }

    /**
     * 构造订单商品校验结果
     *
     * @param goodsInfo       商品明细
     * @param freightCommands 运费命令
     * @return 校验结果
     */
    private OrderGoodsCheckV2Res buildData(List<StoreGoodsDetailRpcVO> goodsInfo,
                                           List<FreightCalcCommand> freightCommands) {
        OrderGoodsCheckV2Res data = new OrderGoodsCheckV2Res();
        data.setGoodsInfo(goodsInfo);
        data.setFreightCommands(freightCommands);
        data.setLocalGoods(Collections.emptyList());
        data.setOutGoods(Collections.emptyList());
        return data;
    }

    /**
     * 执行下单(静音静态安全上下文)
     *
     * @param goodsInfo       商品明细
     * @param freightCommands 运费命令
     * @return 下单结果
     */
    private OrderCreateRes createOrder(List<StoreGoodsDetailRpcVO> goodsInfo,
                                       List<FreightCalcCommand> freightCommands) {
        when(channelApi.queryNowServiceFee(anyLong())).thenReturn(new ChannelNowServiceFeeRes(CHANNEL_ID, 5.0));
        when(supplierApi.settleOrderType(any())).thenReturn(EarningsEnum.SettleType.RECEIVE);
        when(freightDomain.calculateFreight(any())).thenReturn(Money.of(FREIGHT_CENT));
        when(goodsApi.batchQueryStoreInfo(anyList())).thenReturn(Collections.emptyList());

        OrderCreateCommand command = new OrderCreateCommand();
        command.setChannelId(CHANNEL_ID);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(1L);
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            security.when(SecurityUtils::getInfo).thenReturn(new AccountInfo());
            return orderDomain.createOrder(buildData(goodsInfo, freightCommands), command);
        }
    }
}
