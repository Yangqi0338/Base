package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.biz.order.model.res.OrderRefundRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * 售后运费退还判定测试 (A3 签字: 运费一律退, 整单只计一次)
 *
 * @author KC
 */
@DisplayName("售后运费退还判定")
class RefundFreightRefundTest {

    private static final long SPU_ID = 900L;
    private static final long FREIGHT_CENT = 800L;

    @Test
    @DisplayName("SPU 首次售后: 整单运费全额退")
    void firstRefundShouldReturnFullFreight() {
        Set<Long> freightSpuIds = new HashSet<>();
        Money freight = RefundDomainImpl.resolveFreightRefund(spu(0, 0, FREIGHT_CENT), freightSpuIds,
                Map.of(SPU_ID, Money.of(FREIGHT_CENT)));

        assertEquals(FREIGHT_CENT, freight.getCent());
        assertEquals(Set.of(SPU_ID), freightSpuIds, "首次售后应登记该 SPU 已退运费");
    }

    @Test
    @DisplayName("同 SPU 已在售后中/已售后: 不再退运费")
    void nonFirstRefundShouldNotReturnFreight() {
        Map<Long, Money> freightMap = Map.of(SPU_ID, Money.of(FREIGHT_CENT));
        assertEquals(0L, RefundDomainImpl.resolveFreightRefund(spu(1, 0, FREIGHT_CENT), new HashSet<>(), freightMap).getCent());
        assertEquals(0L, RefundDomainImpl.resolveFreightRefund(spu(0, 1, FREIGHT_CENT), new HashSet<>(), freightMap).getCent());
    }

    @Test
    @DisplayName("同一售后单内同 SPU 多行: 只计一次")
    void duplicatedSpuInSameRefundShouldCountOnce() {
        Set<Long> freightSpuIds = new HashSet<>();
        Map<Long, Money> freightMap = Map.of(SPU_ID, Money.of(FREIGHT_CENT));
        assertEquals(FREIGHT_CENT,
                RefundDomainImpl.resolveFreightRefund(spu(0, 0, FREIGHT_CENT), freightSpuIds, freightMap).getCent());
        assertEquals(0L,
                RefundDomainImpl.resolveFreightRefund(spu(0, 0, FREIGHT_CENT), freightSpuIds, freightMap).getCent());
    }

    @Test
    @DisplayName("无建单运费快照时回退 SPU 聚合运费; 空统计或无运费返回 ZERO")
    void missingSnapshotShouldFallbackToAggregatedFreight() {
        assertSame(Money.ZERO, RefundDomainImpl.resolveFreightRefund(null, new HashSet<>(), Map.of()));
        assertEquals(FREIGHT_CENT,
                RefundDomainImpl.resolveFreightRefund(spu(0, 0, FREIGHT_CENT), new HashSet<>(), Map.of()).getCent(),
                "无 sku 金额快照的历史单回退 OrderRefundRes.freightAmount");
        assertEquals(0L,
                RefundDomainImpl.resolveFreightRefund(spu(0, 0, 0L), new HashSet<>(), Map.of()).getCent());
    }

    private static OrderRefundRes spu(int refundedCount, int refundingCount, long freightCent) {
        OrderRefundRes res = new OrderRefundRes();
        res.setSpuId(SPU_ID);
        res.setOrderCount(5);
        res.setRefundedCount(refundedCount);
        res.setRefundingCount(refundingCount);
        res.setFreightAmount(Money.of(freightCent));
        return res;
    }
}
