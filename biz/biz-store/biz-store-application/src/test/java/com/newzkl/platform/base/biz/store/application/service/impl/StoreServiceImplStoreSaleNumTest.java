package com.newzkl.platform.base.biz.store.application.service.impl;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatBalanceInfo;
import com.newzkl.platform.base.biz.store.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreCategoryRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreAccountDomain;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

/**
 * 门店详情累计销量返回测试
 *
 * <p>背景: 门店销量口径改为 BI 回写的历史累计真实销量, 门店详情接口沿用
 * {@code storeSaleNum} 字段返回该累计值, 不再实时汇总在架铺货行销量。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店详情-累计销量返回")
class StoreServiceImplStoreSaleNumTest {

    /** 门店ID */
    private static final Long STORE_ID = 9L;

    /** 渠道商ID */
    private static final Long CHANNEL_ID = 100L;

    /** 持久化的累计总销量 */
    private static final Long TOTAL_SELL_NUM = 8L;

    @Mock
    private StoreDomain storeDomain;

    @Mock
    private StoreAccountDomain storeAccountDomain;

    @Mock
    private ChannelApi channelApi;

    @Mock
    private UserFollowApi userFollowApi;

    @Mock
    private PayApi payApi;

    @Mock
    private GoodsSeatApi goodsSeatApi;
    @Mock
    private AccountApi accountApi;
    @Mock
    private PurseApi purseApi;
    @Mock
    private StoreGoodsRepository storeGoodsRepository;
    @Mock
    private StoreCategoryRepository storeCategoryRepository;

    @InjectMocks
    private StoreServiceImpl storeService;

    @Test
    @DisplayName("门店详情: storeSaleNum 返回持久化累计总销量")
    void shouldReturnTotalSellNumAsStoreSaleNum() {
        when(storeDomain.store(STORE_ID)).thenReturn(storeDTO(TOTAL_SELL_NUM));
        stubStoreSidePorts();

        StoreRes result = storeService.store(STORE_ID);

        assertNotNull(result);
        assertEquals(TOTAL_SELL_NUM, result.getStoreSaleNum());
        // StoreRes 沿用 storeSaleNum 字段, 不对外暴露 totalSellNum
        assertFalse(JSONUtil.toJsonStr(result).contains("totalSellNum"));
    }

    @Test
    @DisplayName("门店详情: 尚无销量时返回 0")
    void shouldReturnZeroWhenTotalSellNumAbsent() {
        when(storeDomain.store(STORE_ID)).thenReturn(storeDTO(null));
        stubStoreSidePorts();

        StoreRes result = storeService.store(STORE_ID);

        assertNotNull(result);
        assertEquals(0L, result.getStoreSaleNum().longValue());
    }

    private StoreDTO storeDTO(Long totalSellNum) {
        StoreDTO storeDTO = new StoreDTO();
        storeDTO.setId(STORE_ID);
        storeDTO.setName("测试门店");
        storeDTO.setChannelId(CHANNEL_ID);
        storeDTO.setTotalSellNum(totalSellNum);
        return storeDTO;
    }

    private void stubStoreSidePorts() {
        when(userFollowApi.countFollower(STORE_ID)).thenReturn(0);
        when(storeAccountDomain.storeAccountCount(anyList())).thenReturn(Map.of(STORE_ID, 3));
        GoodsSeatBalanceInfo seatInfo = new GoodsSeatBalanceInfo();
        seatInfo.setTotal(5);
        seatInfo.setLeft(2);
        when(goodsSeatApi.queryChannelGoodsSeat(any())).thenReturn(seatInfo);
        when(accountApi.queryAccountsByIds(anyList())).thenReturn(Map.of());
        when(purseApi.queryChannelPurchaseBalance(any())).thenReturn(Money.ZERO);
        when(storeGoodsRepository.queryDistributionsList(any())).thenReturn(List.of());
    }
}
