package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreEventApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreMessageApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreCategoryRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreReq;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 门店开业事件发布测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店保存与开业事件")
class StoreDomainImplStoreOpenedTest {

    @Mock
    private StoreRepository storeRepository;
    @Mock
    private UserFollowApi userFollowApi;
    @Mock
    private StoreMessageApi storeMessageApi;
    @Mock
    private StoreCategoryRepository storeCategoryRepository;
    @Mock
    private StoreEventApi storeEventApi;

    @Test
    @DisplayName("首次保存新门店后发布门店开业事件")
    void publishesStoreOpenedWhenCreatingNewStore() {
        StoreReq req = new StoreReq();
        req.setId(100L);
        req.setChannelId(100L);
        req.setName("新门店");
        when(storeRepository.store(any(StoreQuery.class))).thenReturn(null);
        when(storeRepository.storeSave(any(StoreDTO.class))).thenReturn(100L);
        StoreDomainImpl domain = new StoreDomainImpl(storeRepository, userFollowApi, storeMessageApi,
                storeCategoryRepository, storeEventApi);

        Long storeId = domain.storeSave(req);

        assertEquals(100L, storeId);
        verify(storeMessageApi).publishStoreOpened(100L, 100L);
    }

    @Test
    @DisplayName("更新已存在门店不重复发布开业事件")
    void doesNotPublishWhenUpdatingExistingStore() {
        StoreReq req = new StoreReq();
        req.setId(100L);
        req.setChannelId(100L);
        req.setName("已存在门店");
        when(storeRepository.store(any(StoreQuery.class))).thenReturn(new StoreDTO());
        when(storeRepository.storeSave(any(StoreDTO.class))).thenReturn(100L);
        StoreDomainImpl domain = new StoreDomainImpl(storeRepository, userFollowApi, storeMessageApi,
                storeCategoryRepository, storeEventApi);

        domain.storeSave(req);

        verify(storeMessageApi, never()).publishStoreOpened(any(), any());
    }

    @Test
    @DisplayName("仅更新样式编码不发布开业事件")
    void doesNotPublishWhenOnlyUpdatingStyleCode() {
        StoreReq req = new StoreReq();
        req.setId(100L);
        req.setStyleCode("STYLE-1");
        when(storeRepository.store(any(StoreQuery.class))).thenReturn(new StoreDTO());
        when(storeRepository.storeSave(any(StoreDTO.class))).thenReturn(100L);
        StoreDomainImpl domain = new StoreDomainImpl(storeRepository, userFollowApi, storeMessageApi,
                storeCategoryRepository, storeEventApi);

        domain.storeSave(req);

        verify(storeMessageApi, never()).publishStoreOpened(any(), any());
    }
}
