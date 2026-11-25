package com.newzkl.platform.base.biz.market.domain.cci.service.impl;

import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.cci.CciActivityAwardRepository;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.cci.CciActivityGoodsRepository;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.cci.CciActivityRepository;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * CCI 活动商品失效标记联动测试
 *
 * <p>商品销售状态 → 失效标记映射 (在售恢复, 其余置失效) 与受影响活动缓存清除</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CCI 活动商品失效标记联动 syncGoodsValidFlag")
class CciActivityGoodsValidFlagSyncTest {

    private static final List<Long> SPU_IDS = List.of(100L, 200L);

    @Mock
    private CciActivityRepository cciActivityRepository;
    @Mock
    private CciActivityAwardRepository cciActivityAwardRepository;
    @Mock
    private CciActivityGoodsRepository cciActivityGoodsRepository;
    @Mock
    private GoodsApi goodsApi;

    private CciActivityDomainImpl domain;

    @BeforeEach
    void setUp() {
        domain = new CciActivityDomainImpl(cciActivityRepository, cciActivityAwardRepository,
                cciActivityGoodsRepository, goodsApi);
    }

    @Test
    @DisplayName("下架事件 (供应商下架) 置失效并逐活动清缓存")
    void downEventMarksInvalid() {
        when(cciActivityGoodsRepository.listActivityIdsBySpuIds(SPU_IDS)).thenReturn(List.of(1L, 2L));
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            domain.syncGoodsValidFlag(SPU_IDS, SpuEnum.State.DOWN);
            verifyEvicted(redis, 1L, 2L);
        }
        verify(cciActivityGoodsRepository).updateValidFlagBySpuIds(SPU_IDS, CciActivityEnum.GoodsFlag.INVALID);
    }

    @Test
    @DisplayName("仓库中等非在售状态同样置失效")
    void storeStateMarksInvalid() {
        when(cciActivityGoodsRepository.listActivityIdsBySpuIds(SPU_IDS)).thenReturn(List.of(3L));
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            domain.syncGoodsValidFlag(SPU_IDS, SpuEnum.State.STORE);
            verifyEvicted(redis, 3L);
        }
        verify(cciActivityGoodsRepository).updateValidFlagBySpuIds(SPU_IDS, CciActivityEnum.GoodsFlag.INVALID);
    }

    @Test
    @DisplayName("重新上架 (在售) 恢复正常标记")
    void saleEventRestoresNormal() {
        when(cciActivityGoodsRepository.listActivityIdsBySpuIds(SPU_IDS)).thenReturn(List.of(1L));
        try (MockedStatic<RedisUtil> redis = mockStatic(RedisUtil.class)) {
            domain.syncGoodsValidFlag(SPU_IDS, SpuEnum.State.SALE);
            verifyEvicted(redis, 1L);
        }
        verify(cciActivityGoodsRepository).updateValidFlagBySpuIds(SPU_IDS, CciActivityEnum.GoodsFlag.NORMAL);
    }

    @Test
    @DisplayName("空 SPU 集或空状态静默返回, 不触仓储")
    void emptyGuardSkips() {
        domain.syncGoodsValidFlag(List.of(), SpuEnum.State.SALE);
        domain.syncGoodsValidFlag(SPU_IDS, null);
        verifyNoInteractions(cciActivityGoodsRepository);
    }

    /**
     * 断言受影响活动的详情与商品 ID 集缓存均被写后删
     *
     * @param redis 活跃的 RedisUtil 静态 mock
     * @param activityIds 期望被清缓存的活动 ID 集
     */
    private void verifyEvicted(MockedStatic<RedisUtil> redis, Long... activityIds) {
        ArgumentCaptor<String> detailKeys = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> goodsKeys = ArgumentCaptor.forClass(String.class);
        redis.verify(() -> RedisUtil.del(detailKeys.capture(), goodsKeys.capture()), times(activityIds.length));
        for (int i = 0; i < activityIds.length; i++) {
            String activityId = String.valueOf(activityIds[i]);
            assertTrue(detailKeys.getAllValues().get(i).contains(activityId),
                    "详情缓存键应携带活动ID: " + detailKeys.getAllValues().get(i));
            assertTrue(goodsKeys.getAllValues().get(i).contains(activityId),
                    "商品缓存键应携带活动ID: " + goodsKeys.getAllValues().get(i));
        }
        assertEquals(activityIds.length, detailKeys.getAllValues().size());
    }
}
