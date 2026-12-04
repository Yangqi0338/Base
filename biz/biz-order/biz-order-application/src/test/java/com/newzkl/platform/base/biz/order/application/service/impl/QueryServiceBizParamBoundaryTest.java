package com.newzkl.platform.base.biz.order.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 订单业务来源展示边界测试
 *
 * <p>详情接口透出 bizType/bizParam, 列表接口保留 bizType 但不返回参数体</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("订单-业务来源展示边界")
class QueryServiceBizParamBoundaryTest {

    /** 订单号 */
    private static final String ORDER_NO = "O202612030000000001";
    /** 业务类型 */
    private static final String BIZ_TYPE = "appmarket:activity";
    /** 业务参数 */
    private static final String BIZ_PARAM = "{\"appId\":123}";

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderDomain orderDomain;
    @Mock
    private ChannelApi channelApi;
    @Mock
    private RefundRepository refundRepository;
    @Mock
    private AccountApi accountApi;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private SettleRepository settleRepository;

    private QueryServiceImpl queryService;

    @BeforeEach
    void setUp() {
        queryService = new QueryServiceImpl(orderRepository, orderDomain, channelApi, refundRepository, accountApi,
                goodsApi, settleRepository);
    }

    @Test
    @DisplayName("① 详情: 透出业务类型与业务参数")
    void shouldKeepBizParamOnDetail() {
        OrderRes detail = orderRes();
        when(orderDomain.orderAggVO(ORDER_NO)).thenReturn(detail);
        when(orderRepository.deliverListByQuery(any())).thenReturn(List.of());

        OrderRes res = queryService.orderAggVO(ORDER_NO);

        assertEquals(BIZ_TYPE, res.getBizType(), "详情应透出业务类型");
        assertEquals(BIZ_PARAM, res.getBizParam(), "详情应透出业务参数");
    }

    @Test
    @DisplayName("② 列表: 保留业务类型, 不返回业务参数体")
    void shouldClearBizParamOnList() {
        Page<OrderRes> page = new Page<>(1, 10, 1);
        page.setRecords(new ArrayList<>(List.of(orderRes())));
        when(orderDomain.orderAggVOList(any())).thenReturn(page);
        when(orderRepository.deliverListByQuery(any())).thenReturn(List.of());

        Page<OrderRes> result = queryService.orderAggVOList(new OrderQuery());

        OrderRes row = result.getRecords().getFirst();
        assertEquals(BIZ_TYPE, row.getBizType(), "列表应保留业务类型");
        assertNull(row.getBizParam(), "列表不应返回业务参数体");
    }

    /**
     * 构造带业务来源的订单聚合
     *
     * @return 订单聚合
     */
    private OrderRes orderRes() {
        OrderRes orderRes = new OrderRes();
        orderRes.setOrderNo(ORDER_NO);
        orderRes.setOrderState(OrderEnum.State.SUCCESS);
        orderRes.setBizType(BIZ_TYPE);
        orderRes.setBizParam(BIZ_PARAM);
        orderRes.setSkuOrderList(List.of());
        return orderRes;
    }
}
