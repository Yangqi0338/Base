package com.newzkl.platform.base.biz.market.application;

import com.newzkl.platform.base.biz.market.domain.cci.service.CciActivityDomain;
import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderCheckRpcQuery;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityAggregateDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciRefundFlags;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * CciActivityProvider 下单校验出参契约测试
 *
 * @author noah
 */
@DisplayName("CCI 活动下单校验快照")
@ExtendWith(MockitoExtension.class)
class CciActivityProviderTest {

    @Mock
    private CciActivityDomain cciActivityDomain;

    @InjectMocks
    private CciActivityProvider provider;

    private CciOrderCheckRpcQuery query(List<Long> spuIds) {
        CciOrderCheckRpcQuery query = new CciOrderCheckRpcQuery();
        query.setActivityId(1L);
        query.setSpuIds(spuIds);
        return query;
    }

    private CciActivityAggregateDTO runningAggregate() {
        CciActivityDTO activity = new CciActivityDTO();
        activity.setId(1L);
        activity.setActivityNo("CCA20261125001");
        activity.setName("邀请分佣活动");
        activity.setSettleNode(CciActivityEnum.SettleNode.PAY_FINISH);
        activity.setRefundFlags(new CciRefundFlags());
        activity.getRefundFlags().setNoCancel(true);
        activity.getRefundFlags().setNoRefundOnly(false);
        activity.getRefundFlags().setNoExchange(false);
        activity.getRefundFlags().setNoReturnRefund(true);
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        aggregate.setActivity(activity);
        return aggregate;
    }

    @Test
    @DisplayName("活动不可用: usable=false 其余字段为空")
    void checkAndSnapshot_unusable() {
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(null);
        when(cciActivityDomain.usableAt(any(), any())).thenReturn(false);

        CciActivitySnapshotRpcVO vo = provider.checkAndSnapshot(query(List.of(100L)));

        assertFalse(vo.getUsable());
        assertNull(vo.getActivityNo());
        assertNull(vo.getValidSpuIds());
    }

    @Test
    @DisplayName("活动可用: 回填摘要/结算节点/售后限制项, SPU 取交集")
    void checkAndSnapshot_usable_fillFields() {
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(runningAggregate());
        when(cciActivityDomain.usableAt(any(), any())).thenReturn(true);
        when(cciActivityDomain.validSpuIds(1L)).thenReturn(List.of(100L, 200L));

        CciActivitySnapshotRpcVO vo = provider.checkAndSnapshot(query(List.of(200L, 300L)));

        assertTrue(vo.getUsable());
        assertEquals("CCA20261125001", vo.getActivityNo());
        assertEquals("邀请分佣活动", vo.getActivityName());
        assertEquals(CciActivityEnum.SettleNode.PAY_FINISH, vo.getSettleNode());
        assertEquals(List.of(CciActivityEnum.RefundFlag.NO_CANCEL, CciActivityEnum.RefundFlag.NO_RETURN_REFUND),
                vo.getRefundLimitList());
        assertEquals(List.of(200L), vo.getValidSpuIds());
    }

    @Test
    @DisplayName("SPU 集无交集或为空: validSpuIds 返回空集")
    void checkAndSnapshot_spuNoIntersection_empty() {
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(runningAggregate());
        when(cciActivityDomain.usableAt(any(), any())).thenReturn(true);
        when(cciActivityDomain.validSpuIds(1L)).thenReturn(List.of(100L));

        assertEquals(List.of(), provider.checkAndSnapshot(query(List.of(999L))).getValidSpuIds());
        assertEquals(List.of(), provider.checkAndSnapshot(query(null)).getValidSpuIds());
    }

    @Test
    @DisplayName("售后限制未配置: 限制项集合为空视为无限制")
    void checkAndSnapshot_noFlags_null() {
        CciActivityAggregateDTO aggregate = runningAggregate();
        aggregate.getActivity().setRefundFlags(null);
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(aggregate);
        when(cciActivityDomain.usableAt(any(), any())).thenReturn(true);
        when(cciActivityDomain.validSpuIds(1L)).thenReturn(List.of());

        CciActivitySnapshotRpcVO vo = provider.checkAndSnapshot(query(List.of(100L)));

        assertTrue(vo.getUsable());
        assertEquals(List.of(), vo.getRefundLimitList());
        assertEquals(List.of(), vo.getValidSpuIds());
    }
}
