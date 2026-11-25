package com.newzkl.platform.base.biz.market.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.application.service.impl.CciActivityServiceImpl;
import com.newzkl.platform.base.biz.market.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.biz.market.domain.cci.service.CciActivityDomain;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityAggregateDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciChannelGoodsDTO;
import com.newzkl.platform.base.biz.market.model.query.cci.CciActivityQuery;
import com.newzkl.platform.base.biz.market.model.query.cci.CciChannelGoodsQuery;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.when;

/**
 * CciActivityService 编排层测试 (列表商品数 / 详情补商品集 / 选品在活动标记)
 *
 * @author noah
 */
@DisplayName("CCI 活动管理端编排")
@ExtendWith(MockitoExtension.class)
class CciActivityServiceImplTest {

    @Mock
    private CciActivityDomain cciActivityDomain;

    @Mock
    private StoreGoodsApi storeGoodsApi;

    @InjectMocks
    private CciActivityServiceImpl service;

    @Test
    @DisplayName("活动分页逐行填充有效商品数")
    void page_fillsGoodsCountPerRow() {
        CciActivityDTO first = new CciActivityDTO();
        first.setId(1L);
        CciActivityDTO second = new CciActivityDTO();
        second.setId(2L);
        Page<CciActivityDTO> page = new Page<>(1, 10, 2);
        page.setRecords(List.of(first, second));
        when(cciActivityDomain.page(any(CciActivityQuery.class))).thenReturn(page);
        when(cciActivityDomain.goodsCount(1L)).thenReturn(3L);
        when(cciActivityDomain.goodsCount(2L)).thenReturn(0L);

        Page<CciActivityDTO> result = service.page(new CciActivityQuery());

        assertEquals(3L, result.getRecords().get(0).getGoodsCount());
        assertEquals(0L, result.getRecords().get(1).getGoodsCount());
    }

    @Test
    @DisplayName("详情聚合补有效商品集, 不存在抛业务异常")
    void detail_fillsGoodsAndThrowsWhenAbsent() {
        CciActivityAggregateDTO aggregate = new CciActivityAggregateDTO();
        aggregate.setActivity(new CciActivityDTO());
        when(cciActivityDomain.detailAggregate(1L)).thenReturn(aggregate);
        when(cciActivityDomain.listGoods(1L)).thenReturn(List.of());

        assertNotNull(service.detail(1L).getGoods());

        when(cciActivityDomain.detailAggregate(2L)).thenReturn(null);
        assertThrows(PlatformException.class, () -> service.detail(2L));
    }

    @Test
    @DisplayName("选品分页按活动有效商品集回填 inActivity 标记")
    void channelGoods_marksInActivity() {
        CciChannelGoodsQuery query = new CciChannelGoodsQuery();
        query.setActivityId(1L);
        query.setChannelId(100L);
        CciChannelGoodsDTO inActivity = new CciChannelGoodsDTO();
        inActivity.setSpuId(10L);
        CciChannelGoodsDTO notInActivity = new CciChannelGoodsDTO();
        notInActivity.setSpuId(20L);
        Page<CciChannelGoodsDTO> page = new Page<>(1, 10, 2);
        page.setRecords(List.of(inActivity, notInActivity));
        when(storeGoodsApi.pageChannelSelectedSpu(query)).thenReturn(page);
        when(cciActivityDomain.validSpuIds(eq(1L))).thenReturn(List.of(10L));

        Page<CciChannelGoodsDTO> result = service.channelGoods(query);

        assertTrue(result.getRecords().get(0).getInActivity());
        assertFalse(result.getRecords().get(1).getInActivity());
    }
}
