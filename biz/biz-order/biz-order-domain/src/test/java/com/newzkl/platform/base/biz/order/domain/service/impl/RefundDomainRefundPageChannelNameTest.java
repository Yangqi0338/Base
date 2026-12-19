package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundOperationRecordRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.order.model.vo.RefundRes;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 售后分页渠道商名称回填测试
 *
 * <p>按本页去重非空 channelId 批量查渠道商名称回填 channelName, 缺失或空 ID 时为空且不抛错</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("售后分页渠道商名称回填")
class RefundDomainRefundPageChannelNameTest {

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
    private DictApi dictApi;
    @Mock
    private RefundOperationRecordRepository refundOperationRecordRepository;

    private RefundDomainImpl domain() {
        return new RefundDomainImpl(refundRepository, orderRepository, accountApi, goodsApi,
                supplierApi, channelApi, localMessageApi, dictApi, refundOperationRecordRepository);
    }

    private void stubEmptyAuxiliaryLookups() {
        when(goodsApi.batchQueryStoreInfo(anyList())).thenReturn(List.of());
        when(accountApi.listAccountByIds(anyList())).thenReturn(List.of());
    }

    private Page<RefundDTO> pageOf(RefundDTO... records) {
        Page<RefundDTO> page = new Page<>();
        page.setRecords(List.of(records));
        page.setTotal(records.length);
        return page;
    }

    private RefundDTO refund(long id, Long channelId) {
        RefundDTO refund = new RefundDTO();
        refund.setId(id);
        refund.setChannelId(channelId);
        return refund;
    }

    @Test
    @DisplayName("按去重非空渠道商ID批量回填名称, 缺失与空ID返回空")
    void shouldFillChannelNameByDistinctChannelIds() {
        when(refundRepository.refundPage(any(RefundQuery.class))).thenReturn(pageOf(
                refund(1L, 11L), refund(2L, 22L), refund(3L, 11L), refund(4L, 33L), refund(5L, null)));
        stubEmptyAuxiliaryLookups();
        when(channelApi.channelNameMap(List.of(11L, 22L, 33L)))
                .thenReturn(Map.of(11L, "渠道商甲", 22L, "渠道商乙"));

        Page<RefundRes> result = domain().refundPage(new RefundQuery());

        assertEquals("渠道商甲", result.getRecords().get(0).getChannelName());
        assertEquals("渠道商乙", result.getRecords().get(1).getChannelName());
        assertEquals("渠道商甲", result.getRecords().get(2).getChannelName());
        assertNull(result.getRecords().get(3).getChannelName());
        assertEquals(33L, result.getRecords().get(3).getChannelId());
        assertNull(result.getRecords().get(4).getChannelName());
        verify(channelApi).channelNameMap(List.of(11L, 22L, 33L));
    }

    @Test
    @DisplayName("本页渠道商ID全为空时不查询渠道名称")
    void shouldSkipChannelLookupWhenAllChannelIdsNull() {
        when(refundRepository.refundPage(any(RefundQuery.class))).thenReturn(pageOf(refund(1L, null)));
        stubEmptyAuxiliaryLookups();

        Page<RefundRes> result = domain().refundPage(new RefundQuery());

        assertNull(result.getRecords().get(0).getChannelName());
        verify(channelApi, never()).channelNameMap(anyList());
    }
}
