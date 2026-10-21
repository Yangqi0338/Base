package com.newzkl.platform.base.biz.order.action.task;

import com.newzkl.platform.base.biz.order.application.service.RefundService;
import com.newzkl.platform.base.biz.order.domain.service.RefundDomain;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * 售后超时自动同意分派测试
 *
 * <p>重点: 待确认收货超时必须走供应商确认收货全链 (打款 + 结算联动 + 订单收敛),
 * 旧实现只调领域层改到退款中, 售后单永久卡在 MONEY_ING</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("售后超时自动同意分派")
class OrderTaskJobHandlerRefundAgreeTest {

    @Mock
    private RefundService refundService;

    @Mock
    private RefundDomain refundDomain;

    @InjectMocks
    private OrderTaskJobHandler handler;

    @Test
    @DisplayName("待确认收货: 走 supplierConfirmRefundFreight 全链, 不直调领域改态")
    void receiveWaitShouldRunFullConfirmChain() {
        handler.autoAgreeRefund(refund(RefundEnum.State.RECEIVE_WAIT));

        verify(refundService).supplierConfirmRefundFreight(9L);
        verify(refundDomain, never()).confirmRefundFreight(anyLong());
    }

    @Test
    @DisplayName("待渠道商审核: 渠道商身份自动通过")
    void channelWaitShouldAuditAsChannel() {
        handler.autoAgreeRefund(refund(RefundEnum.State.CHANNEL_WAIT));

        verify(refundService).audit(eq(AccountEnum.Identity.CHANNEL), eq(9L), isNull(),
                eq(CommonEnum.YesOrNo.YES), eq("系统自动审核"), eq(true));
    }

    @Test
    @DisplayName("待供应商审核: 供应商身份自动通过")
    void supplierWaitShouldAuditAsSupplier() {
        handler.autoAgreeRefund(refund(RefundEnum.State.SUPPLIER_WAIT));

        verify(refundService).audit(eq(AccountEnum.Identity.SUPPLIER), eq(9L), isNull(),
                eq(CommonEnum.YesOrNo.YES), isNull(), eq(true));
    }

    @Test
    @DisplayName("其它状态: 不动作")
    void otherStateShouldDoNothing() {
        handler.autoAgreeRefund(refund(RefundEnum.State.MONEY_ING));

        verifyNoInteractions(refundService, refundDomain);
    }

    private static RefundDTO refund(RefundEnum.State state) {
        RefundDTO refund = new RefundDTO();
        refund.setId(9L);
        refund.setRefundState(state);
        return refund;
    }
}
