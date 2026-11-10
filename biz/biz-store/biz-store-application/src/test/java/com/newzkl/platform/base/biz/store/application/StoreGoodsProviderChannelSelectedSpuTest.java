package com.newzkl.platform.base.biz.store.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.facade.model.ChannelSelectedSpuRpcQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsInfo;
import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 渠道商已选 SPU 分页测试
 *
 * <p>锁定：selectList 数据源按渠道查 storeGoods SPU 行，筛选/分页下沉，映射保留价格与平台状态</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("渠道商已选SPU分页")
class StoreGoodsProviderChannelSelectedSpuTest {

    private static final Long CHANNEL_ID = 2001L;
    private static final Long SPU_ID = 9001L;

    @Mock
    private StoreGoodsDomain storeGoodsDomain;

    @Mock
    private StoreGoodsRepository storeGoodsRepository;

    @Mock
    private GoodsApi goodsApi;

    @InjectMocks
    private StoreGoodsProvider storeGoodsProvider;

    @Test
    @DisplayName("按渠道查询已选SPU并映射")
    void shouldPageChannelSelectedSpu() {
        StoreGoodsRes row = row();
        Page<StoreGoodsRes> page = new Page<>(1, 10);
        page.setRecords(List.of(row));
        page.setTotal(1);
        when(storeGoodsDomain.queryDistributions(any())).thenReturn(page);

        ChannelSelectedSpuRpcQuery query = new ChannelSelectedSpuRpcQuery();
        query.setChannelId(CHANNEL_ID);
//        query.setName("测试商品");
//        query.setState(StoreGoodsEnum.State.LISTED);
        query.setMarketId(0L);
        query.setCategoryId(88L);
        query.setSpuIdList(List.of(SPU_ID));
        query.setPageNo(2);
        query.setPageSize(20);

        Page<StoreGoodsDetailRpcVO> result = storeGoodsProvider.pageChannelSelectedSpu(query);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        StoreGoodsDetailRpcVO vo = result.getRecords().get(0);
        assertEquals(SPU_ID, vo.getSpuId());
        assertEquals("SPU-9001", vo.getSpuCode());
        assertEquals("测试商品", vo.getSpuName());
        assertEquals("https://img", vo.getSpuImg());
        assertEquals(SpuEnum.State.SALE, vo.getSpuState());
        assertEquals(StoreGoodsEnum.State.UNLISTED, vo.getState());
        assertEquals(StoreGoodsEnum.SubState.PENDING_LISTING, vo.getSubState());
        assertEquals(StoreGoodsEnum.Type.SPU, vo.getDataType());
        assertEquals(Money.of(1000L), vo.getSellPrice());
        assertEquals(Money.of(2000L), vo.getUnitPrice());
        assertEquals(Money.of(800L), vo.getSupplierPrice());

        ArgumentCaptor<StoreGoodsQuery> captor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsDomain).queryDistributions(captor.capture());
        StoreGoodsQuery captured = captor.getValue();
        assertEquals(CHANNEL_ID, captured.getChannelId());
        assertEquals(StoreGoodsEnum.Type.SPU, captured.getDataType());
        assertEquals("测试商品", captured.getName());
//        assertEquals(List.of(StoreGoodsEnum.State.LISTED), captured.getStateList());
        assertEquals(0L, captured.getMarketId());
        assertEquals(List.of(88L), captured.getCategoryIdList());
        assertEquals(List.of(SPU_ID), captured.getSpuIdList());
        assertEquals(2, captured.getPageNo());
        assertEquals(20, captured.getPageSize());
    }

    @Test
    @DisplayName("渠道商为空返回空分页")
    void shouldReturnEmptyWhenChannelMissing() {
        Page<StoreGoodsDetailRpcVO> result = storeGoodsProvider.pageChannelSelectedSpu(new ChannelSelectedSpuRpcQuery());

        assertEquals(0, result.getTotal());
        assertEquals(0, result.getRecords().size());
    }

    /**
     * 构造铺货 SPU 行
     *
     * @return 铺货行
     */
    private static StoreGoodsRes row() {
        StoreGoodsInfo info = new StoreGoodsInfo();
        info.setSpuName("测试商品");
        info.setSpuImg("https://img");

        StoreGoodsRes row = new StoreGoodsRes();
        row.setId(11L);
        row.setGoodsId(11L);
        row.setSpuId(SPU_ID);
        row.setSpuCode("SPU-9001");
        row.setName("测试商品");
        row.setMarketId(0L);
        row.setSource(StoreGoodsEnum.Source.GOODS_DISTRIBUTION);
        row.setSellPrice(Money.of(1000L));
        row.setUnitPrice(Money.of(2000L));
        row.setSupplierPrice(Money.of(800L));
        row.setSellNum(3);
        row.setState(StoreGoodsEnum.State.UNLISTED);
        row.setSubState(StoreGoodsEnum.SubState.PENDING_LISTING);
        row.setSpuState(SpuEnum.State.SALE);
        row.setGoodsInfo(info);
        row.setStoreId(CHANNEL_ID);
        row.setChannelId(CHANNEL_ID);
        row.setCreateTime(LocalDateTime.of(2026, 10, 30, 12, 0));
        return row;
    }
}
