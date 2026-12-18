package com.newzkl.platform.base.biz.user.application.relation.service.impl;

import com.newzkl.platform.base.biz.user.domain.adapt.api.CollectEventApi;
import com.newzkl.platform.base.biz.user.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.biz.user.domain.adapt.repository.UserCollectionRepository;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code UserCollectionServiceImpl} 收藏有效性联动测试 (96 F2)
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器、不连 DB。
 * 锁定: ①上架批量置有效; ②下架批量置失效; ③空列表/空状态直接返回不落库;
 * ④铺货ID去重后一次条件更新。</p>
 *
 * @author KC
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("用户收藏有效性联动-96-F2")
class UserCollectionServiceImplTest {

    /**
     * 铺货记录主键 1
     */
    private static final Long STORE_GOODS_ID_1 = 11L;

    /**
     * 铺货记录主键 2
     */
    private static final Long STORE_GOODS_ID_2 = 12L;

    @Mock
    private UserCollectionRepository userCollectionRepository;

    @Mock
    private StoreGoodsApi storeGoodsApi;

    @Mock
    private CollectEventApi collectEventApi;

    private UserCollectionServiceImpl userCollectionService;

    @BeforeEach
    void setUp() {
        userCollectionService = new UserCollectionServiceImpl(userCollectionRepository, storeGoodsApi, collectEventApi);
    }

    @Test
    @DisplayName("上架: 批量置收藏有效(一次条件更新)")
    void shouldSetCollectionValid() {
        when(userCollectionRepository.validByDistributionIds(anyList(), any())).thenReturn(true);

        userCollectionService.validUserCollection(List.of(STORE_GOODS_ID_1, STORE_GOODS_ID_2), Boolean.TRUE);

        verify(userCollectionRepository).validByDistributionIds(
                eq(List.of(STORE_GOODS_ID_1, STORE_GOODS_ID_2)), eq(CommonEnum.YesOrNo.YES));
    }

    @Test
    @DisplayName("下架: 批量置收藏失效(一次条件更新)")
    void shouldSetCollectionInvalid() {
        when(userCollectionRepository.validByDistributionIds(anyList(), any())).thenReturn(true);

        userCollectionService.validUserCollection(List.of(STORE_GOODS_ID_1), Boolean.FALSE);

        verify(userCollectionRepository).validByDistributionIds(
                eq(List.of(STORE_GOODS_ID_1)), eq(CommonEnum.YesOrNo.NO));
    }

    @Test
    @DisplayName("空列表/null 状态: 直接返回不落库")
    void shouldSkipWhenEmptyInput() {
        userCollectionService.validUserCollection(List.of(), Boolean.TRUE);
        userCollectionService.validUserCollection(null, Boolean.TRUE);
        userCollectionService.validUserCollection(List.of(STORE_GOODS_ID_1), null);
        userCollectionService.validUserCollection(Arrays.asList(null, null), Boolean.FALSE);

        verify(userCollectionRepository, never()).validByDistributionIds(anyList(), any());
    }

    @Test
    @DisplayName("重复铺货ID: 去重后一次条件更新")
    void shouldDistinctStoreGoodsIds() {
        when(userCollectionRepository.validByDistributionIds(anyList(), any())).thenReturn(true);

        List<Long> duplicated = new ArrayList<>();
        duplicated.add(STORE_GOODS_ID_1);
        duplicated.add(STORE_GOODS_ID_1);
        duplicated.add(STORE_GOODS_ID_2);
        userCollectionService.validUserCollection(duplicated, Boolean.FALSE);

        verify(userCollectionRepository).validByDistributionIds(
                eq(List.of(STORE_GOODS_ID_1, STORE_GOODS_ID_2)), eq(CommonEnum.YesOrNo.NO));
    }
}
