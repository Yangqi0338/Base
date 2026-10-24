package com.newzkl.platform.base.biz.order.action.task;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.RefundService;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 售后退款结果查询 job 测试
 *
 * <p>校验只捞退款中的售后单逐张查询, 且单张失败不中断整批</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("售后退款结果查询 job")
class OrderTaskJobHandlerRefundQueryTest {

    @Mock
    private RefundService refundService;
    @Mock
    private RefundRepository refundRepository;
    @InjectMocks
    private OrderTaskJobHandler handler;

    @Test
    @DisplayName("只查退款中售后单, 逐张查询退款结果")
    void shouldQueryEveryMoneyIngRefund() {
        when(refundRepository.page(any(RefundQuery.class))).thenReturn(page(refund(1L), refund(2L)));

        handler.refundQuery(null);

        ArgumentCaptor<RefundQuery> query = ArgumentCaptor.forClass(RefundQuery.class);
        verify(refundRepository).page(query.capture());
        assertEquals(List.of(RefundEnum.State.MONEY_ING), query.getValue().getRefundStateList());
        verify(refundService).refundQuery(1L);
        verify(refundService).refundQuery(2L);
    }

    @Test
    @DisplayName("单张查询失败: 不中断其余售后单")
    void singleFailureShouldNotStopOthers() {
        when(refundRepository.page(any(RefundQuery.class))).thenReturn(page(refund(1L), refund(2L)));
        doThrow(new IllegalStateException("汇付不可用")).when(refundService).refundQuery(1L);

        handler.refundQuery(null);

        verify(refundService).refundQuery(2L);
    }

    private Page<RefundDTO> page(RefundDTO... refunds) {
        Page<RefundDTO> page = new Page<>(1, 10);
        page.setRecords(List.of(refunds));
        return page;
    }

    private RefundDTO refund(Long refundId) {
        RefundDTO refund = new RefundDTO();
        refund.setId(refundId);
        refund.setRefundState(RefundEnum.State.MONEY_ING);
        return refund;
    }
}
