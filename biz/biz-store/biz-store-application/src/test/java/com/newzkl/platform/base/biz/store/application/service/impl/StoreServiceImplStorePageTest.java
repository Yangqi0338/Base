package com.newzkl.platform.base.biz.store.application.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreCategoryRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreAccountDomain;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.dto.StoreExtInfo;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreCategoryQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreCategoryRes;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 门店列表应用层富化与手机号筛选测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店列表应用服务")
class StoreServiceImplStorePageTest {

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
    @DisplayName("手机号无匹配账号时返回空分页且不查询门店")
    void storePage_shouldReturnEmptyWhenPhoneMatchesNoAccount() {
        StoreQuery query = new StoreQuery();
        query.reset();
        query.setPhone("15000000000");
        when(accountApi.queryAccountIdsByPhone("15000000000")).thenReturn(List.of());

        Page<StoreRes> result = storeService.storePage(query);

        assertTrue(result.getRecords().isEmpty());
        assertEquals(0L, result.getTotal());
        verify(storeDomain, never()).storePage(any());
    }

    @Test
    @DisplayName("手机号命中多个账号时写入渠道ID列表")
    void storePage_shouldResolvePhoneToChannelIdList() {
        StoreQuery query = new StoreQuery();
        query.reset();
        query.setPhone("15000009981");
        when(accountApi.queryAccountIdsByPhone("15000009981")).thenReturn(List.of(100L, 200L, 100L));
        when(storeDomain.storePage(query)).thenReturn(new Page<>(1, 10));

        storeService.storePage(query);

        assertEquals(List.of(100L, 200L), query.getChannelIdList());
        verify(storeDomain).storePage(query);
    }

    @Test
    @DisplayName("手机号与渠道ID组合取交集")
    void storePage_shouldIntersectPhoneAccountsWithRequestedChannel() {
        StoreQuery query = new StoreQuery();
        query.reset();
        query.setPhone("15000009981");
        query.setChannelId(200L);
        when(accountApi.queryAccountIdsByPhone("15000009981")).thenReturn(List.of(100L, 200L));

        storeService.storePage(query);

        assertEquals(List.of(200L), query.getChannelIdList());
    }

    @Test
    @DisplayName("手机号与渠道ID无交集时返回空分页")
    void storePage_shouldReturnEmptyWhenPhoneAndChannelDisjoint() {
        StoreQuery query = new StoreQuery();
        query.reset();
        query.setPhone("15000009981");
        query.setChannelId(300L);
        when(accountApi.queryAccountIdsByPhone("15000009981")).thenReturn(List.of(100L, 200L));

        Page<StoreRes> result = storeService.storePage(query);

        assertTrue(result.getRecords().isEmpty());
        verify(storeDomain, never()).storePage(any());
    }

    @Test
    @DisplayName("空记录分页不执行批量富化查询")
    void storePage_shouldShortCircuitEnrichmentWhenRecordsEmpty() {
        StoreQuery query = new StoreQuery();
        query.reset();
        when(storeDomain.storePage(query)).thenReturn(new Page<>(1, 10));

        Page<StoreRes> result = storeService.storePage(query);

        assertTrue(result.getRecords().isEmpty());
        verifyNoInteractions(accountApi, storeAccountDomain, storeGoodsRepository, storeCategoryRepository);
    }

    @Test
    @DisplayName("按当前页门店批量填充账号资料、自营标识、会员数、在售商品数与类目名称")
    void storePage_shouldEnrichListFieldsInBatch() {
        StoreQuery query = new StoreQuery();
        query.reset();
        StoreRes first = storeRes(1L, 100L, 10L, null);
        StoreRes second = storeRes(2L, 200L, 20L, extInfo("已有类目"));
        StoreRes third = storeRes(3L, 300L, null, null);
        Page<StoreRes> page = new Page<>(1, 10);
        page.setTotal(3);
        page.setRecords(List.of(first, second, third));
        when(storeDomain.storePage(query)).thenReturn(page);
        LocalDateTime login1 = LocalDateTime.of(2026, 11, 12, 15, 35, 29);
        LocalDateTime login2 = LocalDateTime.of(2026, 11, 11, 9, 0, 0);
        AccountInfo account1 = accountInfo("15000009981", login1);
        AccountInfo account2 = accountInfo("15000009982", login2);
        when(accountApi.queryAccountsByIds(List.of(100L, 200L, 300L)))
                .thenReturn(Map.of(100L, account1, 200L, account2));
        when(storeAccountDomain.storeAccountCount(List.of(1L, 2L, 3L))).thenReturn(Map.of(1L, 5));
        when(storeGoodsRepository.queryDistributionsList(any(StoreGoodsQuery.class))).thenReturn(List.of(
                goodsRow(1L, 11L), goodsRow(1L, 11L), goodsRow(1L, 12L), goodsRow(2L, 21L)));
        StoreCategoryRes category = new StoreCategoryRes();
        category.setId(10L);
        category.setName("生鲜水果");
        when(storeCategoryRepository.queryList(any(StoreCategoryQuery.class))).thenReturn(List.of(category));

        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(100L);

            storeService.storePage(query);
        }

        assertEquals("15000009981", first.getPhone());
        assertEquals(login1, first.getLastLoginTime());
        assertTrue(first.getSelfOperated());
        assertEquals(5, first.getTotalCustomers());
        assertEquals(2, first.getListedGoodsCount());
        assertEquals("生鲜水果", first.getExtInfo().getCategoryName());

        assertEquals("15000009982", second.getPhone());
        assertEquals(login2, second.getLastLoginTime());
        assertEquals(Boolean.FALSE, second.getSelfOperated());
        assertEquals(0, second.getTotalCustomers());
        assertEquals(1, second.getListedGoodsCount());
        assertEquals("已有类目", second.getExtInfo().getCategoryName());

        assertNull(third.getPhone());
        assertNull(third.getLastLoginTime());
        assertEquals(Boolean.FALSE, third.getSelfOperated());
        assertEquals(0, third.getTotalCustomers());
        assertEquals(0, third.getListedGoodsCount());
        assertNull(third.getExtInfo());

        ArgumentCaptor<StoreGoodsQuery> goodsQueryCaptor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsRepository).queryDistributionsList(goodsQueryCaptor.capture());
        StoreGoodsQuery goodsQuery = goodsQueryCaptor.getValue();
        assertEquals(StoreGoodsEnum.Type.SPU, goodsQuery.getDataType());
        assertEquals(List.of(StoreGoodsEnum.State.LISTED), goodsQuery.getStateList());
        assertEquals(List.of(1L, 2L, 3L), goodsQuery.getStoreIds());
        ArgumentCaptor<StoreCategoryQuery> categoryQueryCaptor = ArgumentCaptor.forClass(StoreCategoryQuery.class);
        verify(storeCategoryRepository).queryList(categoryQueryCaptor.capture());
        assertEquals(List.of(10L), categoryQueryCaptor.getValue().getIdList());
    }

    private StoreRes storeRes(Long id, Long channelId, Long categoryId, StoreExtInfo extInfo) {
        StoreRes res = new StoreRes();
        res.setId(id);
        res.setName("门店-" + id);
        res.setChannelId(channelId);
        res.setCategoryId(categoryId);
        res.setExtInfo(extInfo);
        return res;
    }

    private StoreExtInfo extInfo(String categoryName) {
        StoreExtInfo extInfo = new StoreExtInfo();
        extInfo.setCategoryName(categoryName);
        return extInfo;
    }

    private AccountInfo accountInfo(String phone, LocalDateTime lastLoginTime) {
        AccountInfo info = new AccountInfo();
        info.setPhone(phone);
        info.setLastLoginTime(lastLoginTime);
        return info;
    }

    private StoreGoodsDTO goodsRow(Long storeId, Long spuId) {
        StoreGoodsDTO row = new StoreGoodsDTO();
        row.setStoreId(storeId);
        row.setSpuId(spuId);
        return row;
    }
}
