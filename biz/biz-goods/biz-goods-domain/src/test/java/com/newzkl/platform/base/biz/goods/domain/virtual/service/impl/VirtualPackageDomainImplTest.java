package com.newzkl.platform.base.biz.goods.domain.virtual.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.goods.domain.virtual.repository.VirtualPackageRepository;
import com.newzkl.platform.base.biz.goods.model.goods.entity.VirtualPackageDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.virtual.VirtualPackageQuery;
import com.newzkl.platform.base.biz.goods.model.goods.req.virtual.VirtualPackageCreateReq;
import com.newzkl.platform.base.biz.goods.model.goods.req.virtual.VirtualPackageStateReq;
import com.newzkl.platform.base.biz.goods.model.goods.req.virtual.VirtualPackageUpdateReq;
import com.newzkl.platform.base.biz.goods.model.goods.res.virtual.VirtualPackageRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PackageEnum;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 通用套餐领域服务测试
 *
 * <p>覆盖保存期不变量、启停校验与可售查询规则</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("通用套餐领域服务")
class VirtualPackageDomainImplTest {

    @Mock
    private VirtualPackageRepository virtualPackageRepository;

    @Mock
    private DictApi dictApi;

    @InjectMocks
    private VirtualPackageDomainImpl virtualPackageDomain;

    @Test
    @DisplayName("新增合法套餐默认停用并生成数据")
    void shouldCreatePackageWithDisabledState() {
        when(virtualPackageRepository.countByTypeAndName(any(), any(), any())).thenReturn(0L);

        virtualPackageDomain.create(createReq());

        ArgumentCaptor<VirtualPackageDTO> captor = ArgumentCaptor.forClass(VirtualPackageDTO.class);
        verify(virtualPackageRepository).create(captor.capture());
        assertEquals(CommonEnum.YesOrNo.NO, captor.getValue().getState());
        assertEquals(2, captor.getValue().getSaleScope().size());
    }

    @Test
    @DisplayName("未填结算模式时默认额度直入槽位")
    void shouldDefaultSettlementModeToUnitSlot() throws Exception {
        VirtualPackageCreateReq req = new ObjectMapper().readValue(
                "{\"packageName\":\"默认结算\",\"packageType\":1,\"baseQuota\":100,\"saleScope\":[1001]}",
                VirtualPackageCreateReq.class);
        assertEquals(PackageEnum.SettlementMode.UNIT_SLOT, req.getSettlementMode());

        when(virtualPackageRepository.countByTypeAndName(any(), any(), any())).thenReturn(0L);
        virtualPackageDomain.create(req);

        ArgumentCaptor<VirtualPackageDTO> captor = ArgumentCaptor.forClass(VirtualPackageDTO.class);
        verify(virtualPackageRepository).create(captor.capture());
        assertEquals(PackageEnum.SettlementMode.UNIT_SLOT, captor.getValue().getSettlementMode());
    }

    @Test
    @DisplayName("同类型套餐名称重复拒绝创建")
    void shouldRejectDuplicateName() {
        when(virtualPackageRepository.countByTypeAndName(eq(PackageEnum.Type.SEAT), eq("基础席位"), any()))
                .thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.create(createReq()));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_NAME_DUPLICATE));
        verify(virtualPackageRepository, never()).create(any());
    }

    @Test
    @DisplayName("基础与赠送额度之和为0拒绝创建")
    void shouldRejectZeroQuota() {
        VirtualPackageCreateReq req = createReq();
        req.setBaseQuota(0L);
        req.setGiftQuota(0L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.create(req));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_QUOTA_INVALID));
    }

    @Test
    @DisplayName("划线原价低于现价拒绝创建")
    void shouldRejectOriginalPriceBelowPrice() {
        VirtualPackageCreateReq req = createReq();
        req.setPackagePrice(Money.of(19900L));
        req.setOriginalPrice(Money.of(9900L));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.create(req));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_PRICE_INVALID));
    }

    @Test
    @DisplayName("按单价折算缺少额度单价拒绝创建")
    void shouldRejectUnitPriceModeWithoutPrice() {
        VirtualPackageCreateReq req = createReq();
        req.setSettlementMode(PackageEnum.SettlementMode.UNIT_PRICE);
        req.setQuotaUnitPrice(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.create(req));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_UNIT_PRICE_REQUIRED));
    }

    @Test
    @DisplayName("配置限购数量但缺少限购维度拒绝创建")
    void shouldRejectLimitWithoutDimension() {
        VirtualPackageCreateReq req = createReq();
        req.setPurchaseLimit(1);
        req.setLimitDimension(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.create(req));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_LIMIT_DIMENSION_REQUIRED));
    }

    @Test
    @DisplayName("席位套餐允许配置赠送额度")
    void shouldAllowGiftQuotaForSeatPackage() {
        when(virtualPackageRepository.countByTypeAndName(any(), any(), any())).thenReturn(0L);
        VirtualPackageCreateReq req = createReq();
        req.setGiftQuota(100L);

        virtualPackageDomain.create(req);

        verify(virtualPackageRepository).create(any());
    }

    @Test
    @DisplayName("修改套餐类型拒绝")
    void shouldRejectTypeChangeOnUpdate() {
        VirtualPackageDTO existing = existingPackage();
        when(virtualPackageRepository.detail(1L)).thenReturn(existing);
        VirtualPackageUpdateReq req = updateReq();
        req.setPackageType(PackageEnum.Type.COMPUTING);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.update(req));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_TYPE_IMMUTABLE));
    }

    @Test
    @DisplayName("修改不存在的套餐拒绝")
    void shouldRejectUpdateOfMissingPackage() {
        when(virtualPackageRepository.detail(1L)).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.update(updateReq()));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_NOT_FOUND));
    }

    @Test
    @DisplayName("启用配置非法的套餐拒绝")
    void shouldRejectEnableWithInvalidConfig() {
        VirtualPackageDTO existing = existingPackage();
        existing.setBaseQuota(0L);
        existing.setGiftQuota(0L);
        when(virtualPackageRepository.detail(1L)).thenReturn(existing);
        VirtualPackageStateReq req = new VirtualPackageStateReq();
        req.setId(1L);
        req.setState(CommonEnum.YesOrNo.YES);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.changeState(req));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_QUOTA_INVALID));
        verify(virtualPackageRepository, never()).update(any());
    }

    @Test
    @DisplayName("停用套餐不校验配置")
    void shouldDisableWithoutConfigCheck() {
        when(virtualPackageRepository.detail(1L)).thenReturn(existingPackage());
        VirtualPackageStateReq req = new VirtualPackageStateReq();
        req.setId(1L);
        req.setState(CommonEnum.YesOrNo.NO);

        virtualPackageDomain.changeState(req);

        verify(virtualPackageRepository).update(any());
    }

    @Test
    @DisplayName("身份不在可售范围时详情拒绝")
    void shouldRejectSaleDetailForOutOfScopeIdentity() {
        when(virtualPackageRepository.detail(1L)).thenReturn(existingPackage());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.saleDetail(1L, AccountEnum.Identity.CHANNEL));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_NOT_SALE));
    }

    @Test
    @DisplayName("停用套餐详情拒绝")
    void shouldRejectSaleDetailForDisabledPackage() {
        VirtualPackageDTO existing = existingPackage();
        existing.setState(CommonEnum.YesOrNo.NO);
        when(virtualPackageRepository.detail(1L)).thenReturn(existing);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.saleDetail(1L, AccountEnum.Identity.SUPPLIER));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_NOT_SALE));
    }

    @Test
    @DisplayName("可售详情返回额度单位与已购次数")
    void shouldExposeQuotaUnitAndPurchasedCount() {
        when(virtualPackageRepository.detail(1L)).thenReturn(existingPackage());

        VirtualPackageRes res = virtualPackageDomain.saleDetail(1L, AccountEnum.Identity.SUPPLIER);

        assertEquals("个", res.getQuotaUnit());
        assertEquals(300L, res.getTotalQuota());
        assertEquals(0L, res.getPurchasedCount());
    }

    @Test
    @DisplayName("平台分页返回聚合额度与额度单位")
    void shouldMapPageResult() {
        Page<VirtualPackageDTO> page = new Page<>(1, 10);
        page.setRecords(List.of(existingPackage()));
        page.setTotal(1);
        when(virtualPackageRepository.page(any())).thenReturn(page);

        Page<VirtualPackageRes> result = virtualPackageDomain.page(new VirtualPackageQuery());

        assertEquals(1, result.getRecords().size());
        assertEquals(300L, result.getRecords().get(0).getTotalQuota());
        assertEquals(0L, result.getRecords().get(0).getPurchasedCount());
    }

    @Test
    @DisplayName("席位套餐可售详情按渠道配置补充满减字段")
    void shouldFillSeatPurchaseConfigForChannel() {
        VirtualPackageDTO seatPackage = existingPackage();
        seatPackage.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER, AccountEnum.Identity.CHANNEL));
        when(virtualPackageRepository.detail(1L)).thenReturn(seatPackage);
        when(dictApi.get(DictEnum.Key.CHANNEL_CONFIG.getCode()))
                .thenReturn("{\"seatOriginalPrice\":\"100.00\",\"purchaseMinimumNum\":2}");

        VirtualPackageRes res = virtualPackageDomain.saleDetail(1L, AccountEnum.Identity.CHANNEL);

        assertEquals(Money.of("100"), res.getSeatOriginalPrice());
        assertEquals(2, res.getPurchaseMinimumNum());
    }

    @Test
    @DisplayName("席位套餐可售详情按供应商配置补充满减字段")
    void shouldFillSeatPurchaseConfigForSupplier() {
        when(virtualPackageRepository.detail(1L)).thenReturn(existingPackage());
        when(dictApi.get(DictEnum.Key.SUPPLIER_CONFIG.getCode()))
                .thenReturn("{\"skuSpaceFee\":100,\"purchaseMinimumNum\":1}");

        VirtualPackageRes res = virtualPackageDomain.saleDetail(1L, AccountEnum.Identity.SUPPLIER);

        assertEquals(Money.of(100), res.getSeatOriginalPrice());
        assertEquals(1, res.getPurchaseMinimumNum());
    }

    @Test
    @DisplayName("非席位套餐不补充满减字段")
    void shouldNotFillSeatConfigForNonSeatPackage() {
        VirtualPackageDTO computing = existingPackage();
        computing.setPackageType(PackageEnum.Type.COMPUTING);
        when(virtualPackageRepository.detail(1L)).thenReturn(computing);

        VirtualPackageRes res = virtualPackageDomain.saleDetail(1L, AccountEnum.Identity.SUPPLIER);

        assertNull(res.getSeatOriginalPrice());
        assertNull(res.getPurchaseMinimumNum());
        verify(dictApi, never()).get(any());
    }

    @Test
    @DisplayName("平台详情不补充满减字段")
    void shouldNotFillSeatConfigForPlatformDetail() {
        when(virtualPackageRepository.detail(1L)).thenReturn(existingPackage());

        VirtualPackageRes res = virtualPackageDomain.detail(1L);

        assertNull(res.getSeatOriginalPrice());
        assertNull(res.getPurchaseMinimumNum());
        verify(dictApi, never()).get(any());
    }

    private VirtualPackageCreateReq createReq() {
        VirtualPackageCreateReq req = new VirtualPackageCreateReq();
        req.setPackageName("基础席位");
        req.setPackageType(PackageEnum.Type.SEAT);
        req.setBaseQuota(300L);
        req.setGiftQuota(0L);
        req.setPackagePrice(Money.of(19900L));
        req.setSettlementMode(PackageEnum.SettlementMode.UNIT_SLOT);
        req.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER, AccountEnum.Identity.CHANNEL,
                AccountEnum.Identity.SUPPLIER));
        req.setValidityHours(24);
        req.setSort(1);
        return req;
    }

    private VirtualPackageUpdateReq updateReq() {
        VirtualPackageUpdateReq req = new VirtualPackageUpdateReq();
        req.setId(1L);
        req.setPackageName("基础席位");
        req.setPackageType(PackageEnum.Type.SEAT);
        req.setBaseQuota(300L);
        req.setGiftQuota(0L);
        req.setPackagePrice(Money.of(19900L));
        req.setSettlementMode(PackageEnum.SettlementMode.UNIT_SLOT);
        req.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER));
        return req;
    }

    private VirtualPackageDTO existingPackage() {
        VirtualPackageDTO dto = new VirtualPackageDTO();
        dto.setId(1L);
        dto.setPackageCode("VP001");
        dto.setPackageName("基础席位");
        dto.setPackageType(PackageEnum.Type.SEAT);
        dto.setBaseQuota(300L);
        dto.setGiftQuota(0L);
        dto.setPackagePrice(Money.of(19900L));
        dto.setSettlementMode(PackageEnum.SettlementMode.UNIT_SLOT);
        dto.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER));
        dto.setState(CommonEnum.YesOrNo.YES);
        return dto;
    }
}
