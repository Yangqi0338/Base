package com.newzkl.platform.base.biz.store.domain.store.service.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreEventApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.StoreMessageApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreCategoryRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.model.dto.StoreCategory;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreExtInfo;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreReq;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 门店主营类目名称写入测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店保存与主营类目名称")
class StoreDomainImplCategoryNameTest {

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

    private StoreDomainImpl storeDomain;

    @BeforeEach
    void setUp() {
        storeDomain = new StoreDomainImpl(storeRepository, userFollowApi, storeMessageApi,
                storeCategoryRepository, storeEventApi);
    }

    @Test
    @DisplayName("保存门店按分类ID写入分类名称并保留负责人信息")
    void storeSave_shouldPersistCategoryNameAndContact() {
        StoreReq req = new StoreReq();
        req.setName("新门店");
        req.setChannelId(100L);
        req.setType(10L);
        req.setContactName("张三");
        req.setContactPhone("13800000000");
        when(storeCategoryRepository.detail(10L)).thenReturn(category("生鲜水果"));
        when(storeRepository.storeSave(any(StoreDTO.class))).thenReturn(100L);

        storeDomain.storeSave(req);

        ArgumentCaptor<StoreDTO> captor = ArgumentCaptor.forClass(StoreDTO.class);
        verify(storeRepository).storeSave(captor.capture());
        StoreExtInfo extInfo = captor.getValue().getExtInfo();
        assertEquals("生鲜水果", extInfo.getCategoryName());
        assertEquals("张三", extInfo.getContactName());
        assertEquals("13800000000", extInfo.getContactPhone());
    }

    @Test
    @DisplayName("编辑未传分类时沿用原分类并刷新分类名称")
    void storeEdit_shouldPreserveCategoryAndRefreshName() {
        StoreDTO existing = storeDTO(1L, 10L, "旧类目", "原联系人", "13900000000");
        when(storeRepository.store(any(StoreQuery.class))).thenReturn(existing);
        when(storeCategoryRepository.detail(10L)).thenReturn(category("生鲜水果"));
        StoreReq req = new StoreReq();
        req.setId(1L);
        req.setName("改名门店");

        storeDomain.storeEdit(req);

        ArgumentCaptor<StoreDTO> captor = ArgumentCaptor.forClass(StoreDTO.class);
        verify(storeRepository).storeEdit(captor.capture());
        StoreDTO saved = captor.getValue();
        assertNull(saved.getCategoryId());
        assertEquals("生鲜水果", saved.getExtInfo().getCategoryName());
        assertEquals("原联系人", saved.getExtInfo().getContactName());
        assertEquals("13900000000", saved.getExtInfo().getContactPhone());
    }

    @Test
    @DisplayName("编辑传入负责人时更新负责人并保留分类名称")
    void storeEdit_shouldUpdateContactAndKeepCategoryName() {
        StoreDTO existing = storeDTO(1L, 10L, "生鲜水果", "原联系人", "13900000000");
        when(storeRepository.store(any(StoreQuery.class))).thenReturn(existing);
        when(storeCategoryRepository.detail(10L)).thenReturn(category("生鲜水果"));
        StoreReq req = new StoreReq();
        req.setId(1L);
        req.setContactPhone("13700000000");

        storeDomain.storeEdit(req);

        ArgumentCaptor<StoreDTO> captor = ArgumentCaptor.forClass(StoreDTO.class);
        verify(storeRepository).storeEdit(captor.capture());
        StoreExtInfo extInfo = captor.getValue().getExtInfo();
        assertEquals("生鲜水果", extInfo.getCategoryName());
        assertEquals("原联系人", extInfo.getContactName());
        assertEquals("13700000000", extInfo.getContactPhone());
    }

    @Test
    @DisplayName("分类不存在时保存成功且分类名称为空")
    void storeSave_shouldKeepCategoryNameEmptyWhenCategoryMissing() {
        StoreReq req = new StoreReq();
        req.setName("新门店");
        req.setChannelId(100L);
        req.setType(99L);
        when(storeCategoryRepository.detail(99L)).thenReturn(null);
        when(storeRepository.storeSave(any(StoreDTO.class))).thenReturn(100L);

        storeDomain.storeSave(req);

        ArgumentCaptor<StoreDTO> captor = ArgumentCaptor.forClass(StoreDTO.class);
        verify(storeRepository).storeSave(captor.capture());
        StoreExtInfo extInfo = captor.getValue().getExtInfo();
        if (extInfo != null) {
            assertNull(extInfo.getCategoryName());
        }
    }

    private StoreCategory category(String name) {
        StoreCategory category = new StoreCategory();
        category.setName(name);
        return category;
    }

    private StoreDTO storeDTO(Long id, Long categoryId, String categoryName, String contactName, String contactPhone) {
        StoreDTO dto = new StoreDTO();
        dto.setId(id);
        dto.setCategoryId(categoryId);
        StoreExtInfo extInfo = new StoreExtInfo();
        extInfo.setCategoryName(categoryName);
        extInfo.setContactName(contactName);
        extInfo.setContactPhone(contactPhone);
        dto.setExtInfo(extInfo);
        return dto;
    }
}
