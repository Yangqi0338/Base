package com.newzkl.platform.base.biz.order.infrastructure.adapt.repository.settle;

import com.newzkl.platform.base.biz.order.infrastructure.dao.settle.SettleOrderDAO;
import com.newzkl.platform.base.biz.order.infrastructure.dao.settle.SettleRecordDAO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.SettleOrderDO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.SettleRecordDO;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrderItem;
import com.newzkl.platform.base.biz.order.model.req.SettleTypeListReq;
import com.newzkl.platform.base.biz.order.model.vo.SettleOrderWaitVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * {@code settleTypeList} 快照映射测试
 *
 
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("结算仓储-结算类型明细快照映射")
class SettleRepositoryImplSettleTypeListTest {

    private static final Long RECORD_ID = 500L;
    private static final Long SUPPLIER_ID = 7001L;
    private static final Long TRADE_ORDER_ID = 5001L;
    private static final String ORDER_NO = "ORD20261021001";
    private static final LocalDateTime ORDER_CREATE_TIME = LocalDateTime.of(2026, 10, 18, 9, 0);

    @Mock
    private SettleOrderDAO settleOrderDAO;
    @Mock
    private SettleRecordDAO settleRecordDAO;

    private SettleRepositoryImpl repository;

    @BeforeEach
    void setUp() {
        repository = new SettleRepositoryImpl(settleOrderDAO, settleRecordDAO, null, null);
    }

    @Test
    @DisplayName("type=0 商品行: 订单快照与商品快照分别落到 orderNo+orderId/skuName/createOrderTime")
    void goodsRowShouldMapSnapshotFields() {
        SettleOrderItem goods = item(11L, 0, 3000L, null, null);
        goods.setSpuName("云溪红颜草莓");
        goods.setSpuImg("https://cdn/spu.png");
        goods.setSkuAttr("[{\"name\":\"规格\",\"value\":\"2斤\"}]");
        goods.setSkuCount(2);
        goods.setSkuOrderId(66L);
        stubOrder(goods);

        List<SettleOrderWaitVO> result = repository.settleTypeList(req(0));

        assertEquals(1, result.size());
        SettleOrderWaitVO vo = result.get(0);
        assertEquals(11L, vo.getId());
        assertEquals(SUPPLIER_ID, vo.getSupplierId());
        assertEquals(ORDER_NO, vo.getOrderNo());
        assertEquals(TRADE_ORDER_ID, vo.getOrderId());
        assertEquals(66L, vo.getSkuOrderId());
        assertEquals(0, vo.getType());
        assertEquals(3000L, vo.getOrderMoney().getCent());
        assertEquals("云溪红颜草莓", vo.getSpuName());
        assertEquals("https://cdn/spu.png", vo.getSpuImg());
        assertEquals("[{\"name\":\"规格\",\"value\":\"2斤\"}]", vo.getSkuName());
        assertEquals(2, vo.getSkuCount());
        assertEquals(ORDER_CREATE_TIME, vo.getCreateOrderTime());
        // 非冲正行不得带售后单号
        assertNull(vo.getRefundId());
        // 已结算行: 结算时间取行级实际时刻
        assertEquals(LocalDateTime.of(2026, 10, 22, 3, 0), vo.getSettleTime());
    }

    @Test
    @DisplayName("type=1 运费行: 金额取 freightAmount, 商品快照字段保持为空")
    void freightRowShouldMapFreightAmount() {
        SettleOrderItem freight = item(21L, 1, null, 1200L, null);
        stubOrder(freight);

        List<SettleOrderWaitVO> result = repository.settleTypeList(req(1));

        assertEquals(1, result.size());
        assertEquals(1200L, result.get(0).getOrderMoney().getCent());
        assertNull(result.get(0).getSpuName());
        assertNull(result.get(0).getSkuName());
    }

    @Test
    @DisplayName("type=2 冲正行: 金额取 refundAmount 正数, refundId 透出, 售后状态取订单级")
    void reverseRowShouldMapRefundAmountAndId() {
        SettleOrderItem reverse = item(31L, 2, null, null, 8800L);
        reverse.setRefundId(6001L);
        stubOrder(reverse);

        List<SettleOrderWaitVO> result = repository.settleTypeList(req(2));

        assertEquals(1, result.size());
        assertEquals(8800L, result.get(0).getOrderMoney().getCent());
        assertEquals(6001L, result.get(0).getRefundId());
        assertEquals(RefundEnum.State.SUCCESS.getCode(), result.get(0).getRefundState());
    }

    @Test
    @DisplayName("未结算行: 结算时间取所属结算单的计划结算时刻 (含时分秒)")
    void unsettledRowShouldShowPlanSettleTime() {
        SettleOrderDO row = orderRow(item(61L, 0, 500L, null, null));
        row.setSettled(CommonEnum.YesOrNo.NO);
        when(settleOrderDAO.selectList(any())).thenReturn(Collections.singletonList(row));
        SettleRecordDO record = new SettleRecordDO();
        record.setId(RECORD_ID);
        record.setSettleTime(LocalDateTime.of(2026, 10, 22, 10, 30, 15));
        when(settleRecordDAO.selectById(RECORD_ID)).thenReturn(record);

        List<SettleOrderWaitVO> result = repository.settleTypeList(req(0));

        assertEquals(LocalDateTime.of(2026, 10, 22, 10, 30, 15), result.get(0).getSettleTime());
    }

    @Test
    @DisplayName("金额为 Money 空值时出参回 null 而非 0")
    void blankMoneyShouldMapToNull() {
        stubOrder(item(41L, 0, null, null, null));

        List<SettleOrderWaitVO> result = repository.settleTypeList(req(0));

        assertEquals(1, result.size());
        assertNull(result.get(0).getOrderMoney());
    }

    @Test
    @DisplayName("同单多明细: 仅返回命中 type 的行, 不串类")
    void shouldOnlyReturnMatchingTypeRows() {
        stubOrder(item(51L, 0, 100L, null, null), item(52L, 1, null, 20L, null),
                item(53L, 0, 300L, null, null));

        assertEquals(2, repository.settleTypeList(req(0)).size());
        assertEquals(1, repository.settleTypeList(req(1)).size());
        assertTrue(repository.settleTypeList(req(2)).isEmpty());
    }

    @Test
    @DisplayName("入参缺项或无归属订单时返回空列表")
    void shouldReturnEmptyOnBlankQueryOrNoOrder() {
        assertTrue(repository.settleTypeList(req(null)).isEmpty());
        assertTrue(repository.settleTypeList(null).isEmpty());
        SettleTypeListReq bad = new SettleTypeListReq();
        bad.setSettleRecordId(null);
        bad.setType(0);
        assertTrue(repository.settleTypeList(bad).isEmpty());

        when(settleOrderDAO.selectList(any())).thenReturn(Collections.emptyList());
        assertTrue(repository.settleTypeList(req(0)).isEmpty());
    }

    /**
     * 入参构造
     *
     * @param type 明细类型
     * @return 入参
     */
    private SettleTypeListReq req(Integer type) {
        SettleTypeListReq req = new SettleTypeListReq();
        req.setSettleRecordId(RECORD_ID);
        req.setType(type);
        return req;
    }

    /**
     * 明细构造
     *
     * @param id            明细主键
     * @param itemSource    明细来源
     * @param goodsAmount   货款 (分)
     * @param freightAmount 运费 (分)
     * @param refundAmount  冲正额 (分)
     * @return 明细
     */
    private SettleOrderItem item(Long id, Integer itemSource, Long goodsAmount, Long freightAmount, Long refundAmount) {
        SettleOrderItem item = new SettleOrderItem();
        item.setId(id);
//        item.setItemSource(itemSource);
        item.setSpuId(8001L);
        item.setSkuId(9001L);
        if (goodsAmount != null) {
            item.setGoodsAmount(Money.of(goodsAmount));
        }
        if (freightAmount != null) {
            item.setFreightAmount(Money.of(freightAmount));
        }
        if (refundAmount != null) {
            item.setRefundAmount(Money.of(refundAmount));
        }
        return item;
    }

    /**
     * 装配一张已归属结算单的待结算订单行
     *
     * @param items 行内 JSON 明细
     */
    private void stubOrder(SettleOrderItem... items) {
        SettleOrderDO settleOrderDO = orderRow(items);
        settleOrderDO.setSettled(CommonEnum.YesOrNo.YES);
        settleOrderDO.setSettleTime(LocalDateTime.of(2026, 10, 22, 3, 0));
        when(settleOrderDAO.selectList(any())).thenReturn(Collections.singletonList(settleOrderDO));
    }

    /**
     * 待结算订单行构造 (状态/时间由调用方按场景补)
     *
     * @param items 行内 JSON 明细
     * @return 待结算订单行
     */
    private SettleOrderDO orderRow(SettleOrderItem... items) {
        SettleOrderDO settleOrderDO = new SettleOrderDO();
        settleOrderDO.setId(900L);
        settleOrderDO.setSupplierId(SUPPLIER_ID);
        settleOrderDO.setOrderNo(ORDER_NO);
        settleOrderDO.setOrderId(TRADE_ORDER_ID);
        settleOrderDO.setCreateOrderTime(ORDER_CREATE_TIME);
        settleOrderDO.setSettleRecordId(RECORD_ID);
        settleOrderDO.setRefundState(RefundEnum.State.SUCCESS);
        settleOrderDO.setSettleOrderItem(new ArrayList<>(List.of(items)));
        return settleOrderDO;
    }
}
