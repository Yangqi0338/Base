package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.order.domain.ext.OrderBizExt;
import com.newzkl.platform.base.biz.order.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundOperationRecordRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.req.ApplyPlatformCommand;
import com.newzkl.platform.base.biz.order.model.res.RefundAuditRes;
import com.newzkl.platform.base.biz.order.model.vo.RefundItemVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 售后平台介入领域行为测试 (slug97: 97-R2 平台介入编排)
 *
 * <p>校验: 驳回必须带理由; 通过/驳回均走状态机 + CAS (未命中抛错);
 * 驳回释放本售后单占用的售后中数量; 已拒绝后重新介入须重新占用, 防同 SKU 超退。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("售后平台介入领域服务")
class RefundDomainPlatformTest {

    @Mock
    private RefundRepository refundRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private AccountApi accountApi;
    @Mock
    private GoodsApi goodsApi;
    @Mock
    private SupplierApi supplierApi;
    @Mock
    private ChannelApi channelApi;
    @Mock
    private LocalMessageApi localMessageApi;
    @Mock
    private OrderBizExt orderBizExt;
    @Mock
    private DictApi dictApi;
    @Mock
    private RefundOperationRecordRepository refundOperationRecordRepository;

    private RefundDomainImpl domain() {
        RefundDomainImpl domain = new RefundDomainImpl(refundRepository, orderRepository, accountApi, goodsApi,
                supplierApi, channelApi, localMessageApi, dictApi, refundOperationRecordRepository);
        ReflectionTestUtils.setField(domain, "orderBizExtList", List.of(orderBizExt));
        return domain;
    }

    @Test
    @DisplayName("平台通过: PLATFORM_ING → MONEY_ING, 扩展信息落裁决结果")
    void platformPassShouldMoveToMoneyIng() {
        RefundDTO refund = platformIngRefund();
        when(refundRepository.refund(9L)).thenReturn(refund);
        when(refundRepository.updateState(any(), eq(9L), eq(RefundEnum.State.PLATFORM_ING),
                eq(RefundEnum.State.MONEY_ING))).thenReturn(1);

        RefundAuditRes res = domain().platformPass(9L, "支持买家");

        assertTrue(res.isRefundPass());
        assertEquals(RefundEnum.State.MONEY_ING, res.getNextState());
        assertEquals(List.of("SKUO-1"), res.getSkuOrderNoList());
        ArgumentCaptor<RefundDTO> captor = ArgumentCaptor.forClass(RefundDTO.class);
        verify(refundRepository).updateState(captor.capture(), eq(9L), eq(RefundEnum.State.PLATFORM_ING),
                eq(RefundEnum.State.MONEY_ING));
        assertEquals(CommonEnum.YesOrNo.YES, captor.getValue().getRefundExt().getPlatformResult());
        assertEquals("支持买家", captor.getValue().getRefundExt().getPlatformReason());
        verify(localMessageApi).publishRefundState(any(), eq(RefundEnum.State.PLATFORM_ING),
                eq(RefundEnum.State.MONEY_ING));
    }

    @Test
    @DisplayName("非平台介入态: 拒绝裁决")
    void platformPassShouldRejectWhenNotPlatformIng() {
        RefundDTO refund = platformIngRefund();
        refund.setRefundState(RefundEnum.State.SUPPLIER_WAIT);
        when(refundRepository.refund(9L)).thenReturn(refund);

        assertThrows(BusinessException.class, () -> domain().platformPass(9L, "支持买家"));
        verify(refundRepository, never()).updateState(any(), anyLong(), any(), any());
    }

    @Test
    @DisplayName("驳回未填理由: 直接拒绝, 不改状态")
    void platformRejectShouldRequireReason() {
        assertThrows(BusinessException.class, () -> domain().platformReject(9L, " "));
        verify(refundRepository, never()).updateState(any(), anyLong(), any(), any());
    }

    @Test
    @DisplayName("平台驳回: PLATFORM_ING → REFUSE, 释放本售后单占用的售后中数量")
    void platformRejectShouldReleaseRefundingCount() {
        RefundDTO refund = platformIngRefund();
        when(refundRepository.refund(9L)).thenReturn(refund);
        when(refundRepository.updateState(any(), eq(9L), eq(RefundEnum.State.PLATFORM_ING),
                eq(RefundEnum.State.REFUSE))).thenReturn(1);

        domain().platformReject(9L, "举证不足");

        ArgumentCaptor<RefundDTO> captor = ArgumentCaptor.forClass(RefundDTO.class);
        verify(refundRepository).updateState(captor.capture(), eq(9L), eq(RefundEnum.State.PLATFORM_ING),
                eq(RefundEnum.State.REFUSE));
        assertEquals(CommonEnum.YesOrNo.NO, captor.getValue().getRefundExt().getPlatformResult());
        assertEquals("举证不足", captor.getValue().getRefundExt().getRefuseReason());
        // 只释放本售后单数量, 不整行清零
        verify(orderRepository).skuOrderEditForRefundClose("SKUO-1", 2);
    }

    @Test
    @DisplayName("CAS 未命中: 驳回后续释放不执行 (状态已被并发流转)")
    void platformRejectCasMissShouldSkipRelease() {
        RefundDTO refund = platformIngRefund();
        when(refundRepository.refund(9L)).thenReturn(refund);
        when(refundRepository.updateState(any(), eq(9L), eq(RefundEnum.State.PLATFORM_ING),
                eq(RefundEnum.State.REFUSE))).thenReturn(0);

        assertThrows(BusinessException.class, () -> domain().platformReject(9L, "举证不足"));
        verify(orderRepository, never()).skuOrderEditForRefundClose(any(), any());
    }

    @Test
    @DisplayName("平台已裁决: 不允许再次申请介入")
    void applyPlatformShouldRejectWhenAlreadyDecided() {
        RefundDTO refund = platformIngRefund();
        refund.setRefundExt(new com.newzkl.platform.base.biz.order.model.vo.RefundExt());
        refund.getRefundExt().setPlatformResult(CommonEnum.YesOrNo.NO);
        when(refundRepository.refund(9L)).thenReturn(refund);

        assertThrows(BusinessException.class, () -> domain().applyPlatform(applyCommand()));
        verify(refundRepository, never()).updateState(any(), anyLong(), any(), any());
    }

    @Test
    @DisplayName("已拒绝后重新介入: 重新占用售后中数量后再改状态")
    void applyPlatformFromRefuseShouldOccupyCountFirst() {
        RefundDTO refund = platformIngRefund();
        refund.setRefundState(RefundEnum.State.REFUSE);
        when(refundRepository.refund(9L)).thenReturn(refund);
        when(orderRepository.updateSkuRefundingCount("ORD-1", 100L, 2)).thenReturn(1);
        when(refundRepository.updateState(any(), eq(9L), eq(RefundEnum.State.REFUSE),
                eq(RefundEnum.State.PLATFORM_ING))).thenReturn(1);

        domain().applyPlatform(applyCommand());

        verify(orderRepository).updateSkuRefundingCount("ORD-1", 100L, 2);
        verify(refundRepository).updateState(any(), eq(9L), eq(RefundEnum.State.REFUSE),
                eq(RefundEnum.State.PLATFORM_ING));
    }

    @Test
    @DisplayName("重新介入占位失败(可退数量不足): 抛错, 不改状态")
    void applyPlatformOccupiedFailShouldAbort() {
        RefundDTO refund = platformIngRefund();
        refund.setRefundState(RefundEnum.State.REFUSE);
        when(refundRepository.refund(9L)).thenReturn(refund);
        when(orderRepository.updateSkuRefundingCount("ORD-1", 100L, 2)).thenReturn(0);

        assertThrows(BusinessException.class, () -> domain().applyPlatform(applyCommand()));
        verify(refundRepository, never()).updateState(any(), anyLong(), any(), any());
    }

    private ApplyPlatformCommand applyCommand() {
        ApplyPlatformCommand command = new ApplyPlatformCommand();
        command.setRefundId(9L);
        command.setApplyReason("商家拒绝不合理");
        return command;
    }

    private RefundDTO platformIngRefund() {
        RefundDTO refund = new RefundDTO();
        refund.setId(9L);
        refund.setOrderNo("ORD-1");
        refund.setChannelId(77L);
        refund.setSupplierId(55L);
        refund.setRefundState(RefundEnum.State.PLATFORM_ING);
        refund.setRefundExt(null);
        RefundItemVO item = new RefundItemVO();
        item.setSkuOrderNo("SKUO-1");
        item.setSpuId(200L);
        item.setSkuId(100L);
        item.setCount(2);
        refund.setItem(List.of(item));
        return refund;
    }
}
