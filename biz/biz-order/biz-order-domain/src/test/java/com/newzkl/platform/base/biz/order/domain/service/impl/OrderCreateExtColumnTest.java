package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.freight.FreightDomain;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.pallet.FreightCalcCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.res.OrderCreateRes;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * 下单活动标记透传测试
 *
 * <p>覆盖建单命令 activityId 透传订单扩展列 ext_column2 口径:
 * 活动单 ext_column2=活动ID (订单表活动标记唯一真源, 落库前再由其推导 ext_column1),
 * 普通单 ext_column2 不存值; 订单表活动命名列 (activity_id/activity_no/order_category) 已删除</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("下单-活动标记透传 ext_column2")
class OrderCreateExtColumnTest {

    /** 渠道商ID */
    private static final Long CHANNEL_ID = 3L;
    /** SPU ID */
    private static final Long SPU_ID = 10L;
    /** 供应商ID */
    private static final Long SUPPLIER_ID = 20L;
    /** 活动ID */
    private static final Long ACTIVITY_ID = 3001L;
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
    @DisplayName("活动单: 建单命令 activityId 透传订单聚合 ext_column2")
    void shouldPropagateActivityIdToExtColumn2() {
        OrderCreateRes res = createOrder(ACTIVITY_ID);

        assertEquals(ACTIVITY_ID, res.getOrderAgg().getExtColumn2(), "ext_column2 应存活动ID");
    }

    @Test
    @DisplayName("普通单: ext_column2 不存值")
    void shouldLeaveExtColumn2NullForNormalOrder() {
        OrderCreateRes res = createOrder(null);

        assertNull(res.getOrderAgg().getExtColumn2(), "普通单 ext_column2 应为 null");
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
     * 执行下单(静音静态安全上下文)
     *
     * @param activityId 活动ID, 可空
     * @return 下单结果
     */
    private OrderCreateRes createOrder(Long activityId) {
        when(channelApi.queryNowServiceFee(anyLong())).thenReturn(new ChannelNowServiceFeeRes(CHANNEL_ID, 5.0));
        when(supplierApi.settleOrderType(any())).thenReturn(SettleEnum.Type.RECEIVE);
        when(freightDomain.calculateFreight(any())).thenReturn(Money.of(FREIGHT_CENT));
        when(goodsApi.batchQueryStoreInfo(anyList())).thenReturn(Collections.emptyList());

        OrderGoodsCheckV2Res data = new OrderGoodsCheckV2Res();
        data.setGoodsInfo(List.of(goods()));
        data.setFreightCommands(List.of());
        data.setLocalGoods(Collections.emptyList());
        data.setOutGoods(Collections.emptyList());

        OrderCreateCommand command = new OrderCreateCommand();
        command.setChannelId(CHANNEL_ID);
        command.setActivityId(activityId);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(1L);
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            security.when(SecurityUtils::getInfo).thenReturn(new AccountInfo());
            return orderDomain.createOrder(data, command);
        }
    }
}
