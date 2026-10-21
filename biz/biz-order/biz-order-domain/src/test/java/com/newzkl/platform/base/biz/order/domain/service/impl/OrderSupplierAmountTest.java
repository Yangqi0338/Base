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
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ChannelNowServiceFeeRes;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * 下单供应商货款(supplierAmount)取价口径测试 (96-R3)
 *
 * <p>背景: 铺货装配曾把 {@code spu.unit_price}(建议零售价)写入 spuSupplyPrice,
 * 订单侧据此算 supplierAmount, 导致供应商结算价=建议零售价。修复后口径:
 * SKU 供货价优先, 空则退 SPU 聚合供货价兜底, 两者皆空显式拦截;</p>
 *
 * <p>覆盖: ① 供货价 × 数量 (+运费单列口径) ② SKU 供货价为空时的兜底/拦截
 * ③ 多规格订单各 SKU 取各自供货价。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("下单-供应商货款取价口径(96-R3)")
class OrderSupplierAmountTest {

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
     * SKU 有供货价: supplierAmount = skuSupplyPrice × 数量, 运费单列不并入货款
     */
    @Test
    @DisplayName("① 下单: supplierAmount = sku.supplyPrice × qty, 运费单列")
    void shouldUseSkuSupplyPriceTimesQty() {
        StoreGoodsDetailRpcVO goods = goods(100L, 3, Money.of(9_999L), Money.of(1_234L), Money.of(888L));
        OrderCreateRes res = createOrder(Collections.singletonList(goods), Collections.singletonList(freightCommand()));

        SkuOrderVO skuOrder = singleSkuOrder(res);
        // 1234 × 3 = 3702, 与建议零售价 9999 × 3 无关
        assertEquals(3_702L, skuOrder.getAmount().getSupplierAmount().getCent(), "货款=SKU供货价×数量");
        assertEquals(1_234L, skuOrder.getSkuInfo().getSupplierPrice().getCent(), "快照单价取 SKU 供货价");
        // 运费单列: 结算单按 goodsAmount + freightAmount 计, 不并入 supplierAmount
        assertEquals(FREIGHT_CENT, skuOrder.getAmount().getFreightAmount().getCent(), "运费单列");
    }

    /**
     * SKU 供货价为空: 退 SPU 聚合供货价兜底, 不得回退建议零售价
     */
    @Test
    @DisplayName("② SKU 供货价为空: 退 SPU 聚合供货价兜底")
    void shouldFallbackToSpuSupplyPriceWhenSkuPriceMissing() {
        // 铺货表建议零售价 unitPrice 仍为 9999, 但兜底价取 SPU 聚合供货价 700
        StoreGoodsDetailRpcVO goods = goods(100L, 2, Money.of(9_999L), null, Money.of(700L));
        OrderCreateRes res = createOrder(Collections.singletonList(goods), Collections.emptyList());

        SkuOrderVO skuOrder = singleSkuOrder(res);
        assertEquals(1_400L, skuOrder.getAmount().getSupplierAmount().getCent(), "700 × 2, 不能用 9999");
        assertEquals(700L, skuOrder.getSkuInfo().getSupplierPrice().getCent(), "快照单价取兜底供货价");
    }

    /**
     * SKU 与 SPU 供货价均为空: 显式拦截下单, 不得静默按 0 元或建议零售价结算
     */
    @Test
    @DisplayName("② SKU 与 SPU 供货价均空: 显式拦截下单")
    void shouldRejectOrderWhenAllSupplyPriceMissing() {
        StoreGoodsDetailRpcVO goods = goods(100L, 1, Money.of(9_999L), null, null);
        OrderGoodsCheckV2Res data = buildData(Collections.singletonList(goods), Collections.emptyList());

        PlatformException ex = assertThrows(PlatformException.class, () -> createOrder(data));
        assertTrue(ex.getMessage().contains("供货价缺失"), "异常需明确提示供货价缺失: " + ex.getMessage());
    }

    /**
     * 多规格订单: 各 SKU 取各自供货价, 不串价
     */
    @Test
    @DisplayName("③ 多规格订单: 各 SKU 各取自身供货价")
    void shouldUseEachSkuOwnSupplyPriceInMultiSpecOrder() {
        StoreGoodsDetailRpcVO specA = goods(100L, 2, Money.of(9_999L), Money.of(1_000L), null);
        StoreGoodsDetailRpcVO specB = goods(101L, 3, Money.of(9_999L), Money.of(1_500L), null);
        List<StoreGoodsDetailRpcVO> goodsInfo = new ArrayList<>();
        goodsInfo.add(specA);
        goodsInfo.add(specB);
        OrderCreateRes res = createOrder(goodsInfo, Collections.singletonList(freightCommand()));

        List<SkuOrderVO> skuOrders = res.getOrderAgg().getSkuOrderList();
        assertEquals(2, skuOrders.size(), "两条 SKU 明细");
        assertEquals(2_000L, skuOrders.get(0).getAmount().getSupplierAmount().getCent(), "1000×2");
        assertEquals(4_500L, skuOrders.get(1).getAmount().getSupplierAmount().getCent(), "1500×3");
        assertEquals(1_000L, skuOrders.get(0).getSkuInfo().getSupplierPrice().getCent());
        assertEquals(1_500L, skuOrders.get(1).getSkuInfo().getSupplierPrice().getCent());
        // 同 SPU 运费只落首个 SKU, 避免重复累加
        assertEquals(FREIGHT_CENT, skuOrders.get(0).getAmount().getFreightAmount().getCent(), "首个 SKU 落运费");
        assertEquals(0L, skuOrders.get(1).getAmount().getFreightAmount().getCent(), "后续 SKU 运费为 0");
    }

    /**
     * 构造铺货商品明细
     *
     * @param skuId          SKU ID
     * @param qty            购买数量
     * @param unitPrice      建议零售价(旧口径误用的值)
     * @param skuSupplyPrice SKU 供货价, 可空
     * @param spuSupplyPrice SPU 聚合供货价, 可空
     * @return 铺货明细
     */
    private StoreGoodsDetailRpcVO goods(Long skuId, Integer qty, Money unitPrice,
                                        Money skuSupplyPrice, Money spuSupplyPrice) {
        StoreGoodsDetailRpcVO goods = new StoreGoodsDetailRpcVO();
        goods.setId(skuId);
        goods.setGoodsId(SPU_ID);
        goods.setSpuId(SPU_ID);
        goods.setSkuId(skuId);
        goods.setStoreId(1L);
        goods.setChannelId(CHANNEL_ID);
        goods.setSupplierId(SUPPLIER_ID);
        goods.setBugNum(qty);
        goods.setUnitPrice(unitPrice);
        goods.setSkuSupplyPrice(skuSupplyPrice);
        goods.setSpuSupplyPrice(spuSupplyPrice);
        // 铺货表自身金额字段, 保持与历史一致(供货价按铺货表 supplier_price 计 goodsAmount)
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
        return createOrder(buildData(goodsInfo, freightCommands));
    }

    /**
     * 执行下单(静音静态安全上下文)
     *
     * @param data 订单商品校验结果
     * @return 下单结果
     */
    private OrderCreateRes createOrder(OrderGoodsCheckV2Res data) {
        when(channelApi.queryNowServiceFee(anyLong())).thenReturn(new ChannelNowServiceFeeRes(CHANNEL_ID, 5.0));
        when(supplierApi.settleOrderType(any())).thenReturn(EarningsEnum.SettleType.RECEIVE);
        when(freightDomain.calculateFreight(any())).thenReturn(Money.of(FREIGHT_CENT));
        when(goodsApi.batchQueryStoreInfo(anyList())).thenReturn(Collections.emptyList());

        OrderCreateCommand command = new OrderCreateCommand();
        command.setChannelId(CHANNEL_ID);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(1L);
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            security.when(SecurityUtils::getNickName).thenReturn("tester");
            return orderDomain.createOrder(data, command);
        }
    }

    /**
     * 取唯一 SKU 订单
     *
     * @param res 下单结果
     * @return SKU 订单
     */
    private SkuOrderVO singleSkuOrder(OrderCreateRes res) {
        assertNotNull(res.getOrderAgg(), "交易单聚合不能为空");
        List<SkuOrderVO> skuOrders = res.getOrderAgg().getSkuOrderList();
        assertEquals(1, skuOrders.size(), "单 SKU 明细");
        return skuOrders.get(0);
    }
}
