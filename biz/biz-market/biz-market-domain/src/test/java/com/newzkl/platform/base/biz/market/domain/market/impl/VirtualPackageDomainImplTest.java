package com.newzkl.platform.base.biz.market.domain.market.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.PackagePurchaseRecordApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.PrivilegeLevelApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.VirtualPackageRepository;
import com.newzkl.platform.base.biz.market.model.dto.market.PrivilegeLevelDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.VirtualPackageDTO;
import com.newzkl.platform.base.biz.market.model.query.market.VirtualPackageQuery;
import com.newzkl.platform.base.biz.market.model.req.market.VirtualPackageCreateReq;
import com.newzkl.platform.base.biz.market.model.req.market.VirtualPackageStateReq;
import com.newzkl.platform.base.biz.market.model.req.market.VirtualPackageUpdateReq;
import com.newzkl.platform.base.biz.market.model.vo.market.VirtualPackageRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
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
import static org.mockito.Mockito.times;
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

    @Mock
    private PrivilegeLevelApi privilegeLevelApi;

    @Mock
    private PackagePurchaseRecordApi packagePurchaseRecordApi;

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
        assertEquals("限时特惠", captor.getValue().getOriginalPriceDesc());
        assertEquals(List.of("专属客服", "优先审核"), captor.getValue().getBenefitDescriptions());
        assertEquals(24, captor.getValue().getBaseValidityHours());
        assertEquals(48, captor.getValue().getGiftValidityHours());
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
    @DisplayName("基础额度有效期小于等于0拒绝创建")
    void shouldRejectNonPositiveBaseValidity() {
        VirtualPackageCreateReq req = createReq();
        req.setBaseValidityHours(0);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.create(req));
        assertTrue(exception.equalsCode(BaseErrorCode.PARAM));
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
                () -> virtualPackageDomain.saleDetail(1L, 100L, AccountEnum.Identity.CHANNEL));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_NOT_SALE));
    }

    @Test
    @DisplayName("停用套餐详情拒绝")
    void shouldRejectSaleDetailForDisabledPackage() {
        VirtualPackageDTO existing = existingPackage();
        existing.setState(CommonEnum.YesOrNo.NO);
        when(virtualPackageRepository.detail(1L)).thenReturn(existing);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.saleDetail(1L, 100L, AccountEnum.Identity.SUPPLIER));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_NOT_SALE));
    }

    @Test
    @DisplayName("可售详情返回额度单位与已购次数")
    void shouldExposeQuotaUnitAndPurchasedCount() {
        when(virtualPackageRepository.detail(1L)).thenReturn(existingPackage());

        VirtualPackageRes res = virtualPackageDomain.saleDetail(1L, 100L, AccountEnum.Identity.SUPPLIER);

        assertEquals("个", res.getQuotaUnit());
        assertEquals(300L, res.getTotalQuota());
        assertEquals(0L, res.getPurchasedCount());
        assertEquals("限时特惠", res.getOriginalPriceDesc());
        assertEquals(List.of("专属客服", "优先审核"), res.getBenefitDescriptions());
        assertEquals(24, res.getBaseValidityHours());
        assertEquals(48, res.getGiftValidityHours());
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

        VirtualPackageRes res = virtualPackageDomain.saleDetail(1L, 100L, AccountEnum.Identity.CHANNEL);

        assertEquals(Money.of("100"), res.getSeatOriginalPrice());
        assertEquals(2, res.getPurchaseMinimumNum());
    }

    @Test
    @DisplayName("席位套餐可售详情按供应商配置补充满减字段")
    void shouldFillSeatPurchaseConfigForSupplier() {
        when(virtualPackageRepository.detail(1L)).thenReturn(existingPackage());
        when(dictApi.get(DictEnum.Key.SUPPLIER_CONFIG.getCode()))
                .thenReturn("{\"skuSpaceFee\":100,\"purchaseMinimumNum\":1}");

        VirtualPackageRes res = virtualPackageDomain.saleDetail(1L, 100L, AccountEnum.Identity.SUPPLIER);

        assertEquals(Money.of(100), res.getSeatOriginalPrice());
        assertEquals(1, res.getPurchaseMinimumNum());
    }

    @Test
    @DisplayName("非席位套餐不补充满减字段")
    void shouldNotFillSeatConfigForNonSeatPackage() {
        VirtualPackageDTO computing = existingPackage();
        computing.setPackageType(PackageEnum.Type.COMPUTING);
        when(virtualPackageRepository.detail(1L)).thenReturn(computing);

        VirtualPackageRes res = virtualPackageDomain.saleDetail(1L, 100L, AccountEnum.Identity.SUPPLIER);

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

    @Test
    @DisplayName("按类型查询套餐 ID 包含停用套餐")
    void shouldListPackageIdsByTypeIncludingDisabled() {
        VirtualPackageDTO disabled = existingPackage();
        disabled.setId(2L);
        disabled.setState(CommonEnum.YesOrNo.NO);
        when(virtualPackageRepository.list(any())).thenReturn(List.of(existingPackage(), disabled));

        List<Long> ids = virtualPackageDomain.listPackageIds(PackageEnum.Type.SEAT);

        assertEquals(List.of(1L, 2L), ids);
        ArgumentCaptor<VirtualPackageQuery> captor = ArgumentCaptor.forClass(VirtualPackageQuery.class);
        verify(virtualPackageRepository).list(captor.capture());
        assertEquals(PackageEnum.Type.SEAT, captor.getValue().getPackageType());
        assertNull(captor.getValue().getState());
    }

    @Test
    @DisplayName("创建服务套餐绑定等级且不配置额度")
    void shouldCreateServicePackage() {
        when(virtualPackageRepository.countByTypeAndName(any(), any(), any())).thenReturn(0L);
        when(privilegeLevelApi.level(1L)).thenReturn(supplierLevel());

        virtualPackageDomain.create(serviceCreateReq());

        ArgumentCaptor<VirtualPackageDTO> captor = ArgumentCaptor.forClass(VirtualPackageDTO.class);
        verify(virtualPackageRepository).create(captor.capture());
        assertEquals(PackageEnum.Type.SERVICE, captor.getValue().getPackageType());
        assertEquals(1L, captor.getValue().getLevelId());
        assertNull(captor.getValue().getBaseQuota());
        assertEquals(8760, captor.getValue().getBaseValidityHours());
        verify(privilegeLevelApi, never()).listLevels(any(), any());
    }

    @Test
    @DisplayName("新增服务套餐未传等级时默认企业服务一级")
    void shouldFillDefaultEnterpriseLevelWhenMissing() {
        when(virtualPackageRepository.countByTypeAndName(any(), any(), any())).thenReturn(0L);
        PrivilegeLevelDTO level2 = supplierLevel();
        level2.setId(2L);
        level2.setValue(2);
        when(privilegeLevelApi.listLevels(AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(List.of(level2, supplierLevel()));
        when(privilegeLevelApi.level(1L)).thenReturn(supplierLevel());
        VirtualPackageCreateReq req = serviceCreateReq();
        req.setLevelId(null);

        virtualPackageDomain.create(req);

        ArgumentCaptor<VirtualPackageDTO> captor = ArgumentCaptor.forClass(VirtualPackageDTO.class);
        verify(virtualPackageRepository).create(captor.capture());
        assertEquals(1L, captor.getValue().getLevelId());
    }

    @Test
    @DisplayName("服务套餐配置额度拒绝")
    void shouldRejectServiceQuota() {
        VirtualPackageCreateReq req = serviceCreateReq();
        req.setBaseQuota(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.create(req));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_SERVICE_QUOTA_FORBIDDEN));
        verify(virtualPackageRepository, never()).create(any());
    }

    @Test
    @DisplayName("新增服务套餐默认等级缺失时拒绝")
    void shouldRejectMissingDefaultEnterpriseLevel() {
        PrivilegeLevelDTO level2 = supplierLevel();
        level2.setId(2L);
        level2.setValue(2);
        when(privilegeLevelApi.listLevels(AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(List.of(level2));
        VirtualPackageCreateReq req = serviceCreateReq();
        req.setLevelId(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.create(req));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_LEVEL_NOT_FOUND));
        verify(virtualPackageRepository, never()).create(any());
    }

    @Test
    @DisplayName("服务套餐等级不存在拒绝")
    void shouldRejectMissingServiceLevel() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.create(serviceCreateReq()));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_LEVEL_NOT_FOUND));
    }

    @Test
    @DisplayName("服务套餐可售端与等级端不一致拒绝")
    void shouldRejectServiceScopeMismatch() {
        when(privilegeLevelApi.level(1L)).thenReturn(supplierLevel());
        VirtualPackageCreateReq req = serviceCreateReq();
        req.setSaleScope(List.of(AccountEnum.Identity.CHANNEL));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.create(req));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_LEVEL_SCOPE_MISMATCH));
    }

    @Test
    @DisplayName("服务套餐允许配置购买次数限购")
    void shouldAllowServicePurchaseLimit() {
        when(virtualPackageRepository.countByTypeAndName(any(), any(), any())).thenReturn(0L);
        when(privilegeLevelApi.level(1L)).thenReturn(supplierLevel());
        VirtualPackageCreateReq req = serviceCreateReq();
        req.setPurchaseLimit(2);
        req.setLimitDimension(PackageEnum.LimitDimension.ACCOUNT_PACKAGE);

        virtualPackageDomain.create(req);

        ArgumentCaptor<VirtualPackageDTO> captor = ArgumentCaptor.forClass(VirtualPackageDTO.class);
        verify(virtualPackageRepository).create(captor.capture());
        assertEquals(2, captor.getValue().getPurchaseLimit());
        assertEquals(PackageEnum.LimitDimension.ACCOUNT_PACKAGE, captor.getValue().getLimitDimension());
    }

    @Test
    @DisplayName("服务套餐配置限购未指定维度拒绝")
    void shouldRejectServicePurchaseLimitWithoutDimension() {
        VirtualPackageCreateReq req = serviceCreateReq();
        req.setPurchaseLimit(1);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.create(req));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_LIMIT_DIMENSION_REQUIRED));
    }

    @Test
    @DisplayName("修改服务套餐未传等级时默认企业服务一级")
    void shouldFillDefaultEnterpriseLevelOnUpdateWhenMissing() {
        when(virtualPackageRepository.detail(1L)).thenReturn(servicePackage());
        PrivilegeLevelDTO level2 = supplierLevel();
        level2.setId(2L);
        level2.setValue(2);
        when(privilegeLevelApi.listLevels(AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(List.of(level2, supplierLevel()));
        when(privilegeLevelApi.level(1L)).thenReturn(supplierLevel());
        when(virtualPackageRepository.countByTypeAndName(any(), any(), any())).thenReturn(0L);
        VirtualPackageUpdateReq req = serviceUpdateReq();
        req.setLevelId(null);

        virtualPackageDomain.update(req);

        ArgumentCaptor<VirtualPackageDTO> captor = ArgumentCaptor.forClass(VirtualPackageDTO.class);
        verify(virtualPackageRepository).update(captor.capture());
        assertEquals(1L, captor.getValue().getLevelId());
    }

    @Test
    @DisplayName("修改服务套餐显式传等级不查询默认等级")
    void shouldKeepExplicitLevelOnUpdate() {
        when(virtualPackageRepository.detail(1L)).thenReturn(servicePackage());
        when(privilegeLevelApi.level(1L)).thenReturn(supplierLevel());
        when(virtualPackageRepository.countByTypeAndName(any(), any(), any())).thenReturn(0L);

        virtualPackageDomain.update(serviceUpdateReq());

        ArgumentCaptor<VirtualPackageDTO> captor = ArgumentCaptor.forClass(VirtualPackageDTO.class);
        verify(virtualPackageRepository).update(captor.capture());
        assertEquals(1L, captor.getValue().getLevelId());
        verify(privilegeLevelApi, never()).listLevels(any(), any());
    }

    @Test
    @DisplayName("修改服务套餐默认等级缺失时拒绝")
    void shouldRejectMissingDefaultEnterpriseLevelOnUpdate() {
        when(virtualPackageRepository.detail(1L)).thenReturn(servicePackage());
        PrivilegeLevelDTO level2 = supplierLevel();
        level2.setId(2L);
        level2.setValue(2);
        when(privilegeLevelApi.listLevels(AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(List.of(level2));
        VirtualPackageUpdateReq req = serviceUpdateReq();
        req.setLevelId(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.update(req));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_LEVEL_NOT_FOUND));
        verify(virtualPackageRepository, never()).update(any());
    }

    @Test
    @DisplayName("服务套餐缺少基础有效期拒绝")
    void shouldRejectServiceWithoutBaseValidity() {
        VirtualPackageCreateReq req = serviceCreateReq();
        req.setBaseValidityHours(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.create(req));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_SERVICE_VALIDITY_REQUIRED));
    }

    @Test
    @DisplayName("额度套餐不能关联等级")
    void shouldRejectLevelForQuotaPackage() {
        VirtualPackageCreateReq req = createReq();
        req.setLevelId(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageDomain.create(req));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_LEVEL_FORBIDDEN));
    }

    @Test
    @DisplayName("服务套餐详情返回等级信息且不返回额度")
    void shouldExposeLevelInfoForServiceDetail() {
        when(virtualPackageRepository.detail(1L)).thenReturn(servicePackage());
        when(privilegeLevelApi.level(1L)).thenReturn(supplierLevel());

        VirtualPackageRes res = virtualPackageDomain.detail(1L);

        assertEquals("企业服务一级", res.getLevelName());
        assertEquals(1, res.getLevelValue());
        assertNull(res.getTotalQuota());
        assertNull(res.getQuotaUnit());
    }

    @Test
    @DisplayName("可售分页填充限购与已购次数")
    void shouldFillPurchaseInfoOnSalePage() {
        VirtualPackageDTO pkg = servicePackage();
        pkg.setPurchaseLimit(2);
        pkg.setLimitDimension(PackageEnum.LimitDimension.ACCOUNT_PACKAGE);
        Page<VirtualPackageDTO> page = new Page<>(1, 10);
        page.setRecords(List.of(pkg));
        when(virtualPackageRepository.page(any())).thenReturn(page);
        when(privilegeLevelApi.level(1L)).thenReturn(supplierLevel());
        when(packagePurchaseRecordApi.countPurchased(100L, AccountEnum.Identity.SUPPLIER, List.of(1L)))
                .thenReturn(1L);
        VirtualPackageQuery query = new VirtualPackageQuery();
        query.setIdentity(AccountEnum.Identity.SUPPLIER);
        query.setAccountId(100L);

        Page<VirtualPackageRes> result = virtualPackageDomain.salePage(query);

        assertEquals(2, result.getRecords().get(0).getPurchaseLimit());
        assertEquals(1L, result.getRecords().get(0).getPurchasedCount());
    }

    @Test
    @DisplayName("可售分页按类型维度只统计一次已购次数")
    void shouldCountPurchasedOnceForAccountTypeOnSalePage() {
        VirtualPackageDTO first = servicePackage();
        first.setPurchaseLimit(2);
        first.setLimitDimension(PackageEnum.LimitDimension.ACCOUNT_TYPE);
        VirtualPackageDTO second = servicePackage();
        second.setId(2L);
        second.setPurchaseLimit(2);
        second.setLimitDimension(PackageEnum.LimitDimension.ACCOUNT_TYPE);
        Page<VirtualPackageDTO> page = new Page<>(1, 10);
        page.setRecords(List.of(first, second));
        when(virtualPackageRepository.page(any())).thenReturn(page);
        when(privilegeLevelApi.level(1L)).thenReturn(supplierLevel());
        when(virtualPackageRepository.list(any())).thenReturn(List.of(first, second));
        when(packagePurchaseRecordApi.countPurchased(100L, AccountEnum.Identity.SUPPLIER, List.of(1L, 2L)))
                .thenReturn(3L);
        VirtualPackageQuery query = new VirtualPackageQuery();
        query.setIdentity(AccountEnum.Identity.SUPPLIER);
        query.setAccountId(100L);

        Page<VirtualPackageRes> result = virtualPackageDomain.salePage(query);

        assertEquals(3L, result.getRecords().get(0).getPurchasedCount());
        assertEquals(3L, result.getRecords().get(1).getPurchasedCount());
        verify(packagePurchaseRecordApi, times(1)).countPurchased(100L, AccountEnum.Identity.SUPPLIER,
                List.of(1L, 2L));
    }

    @Test
    @DisplayName("服务套餐可售详情返回等级与有效期")
    void shouldExposeServiceSaleDetail() {
        VirtualPackageDTO pkg = servicePackage();
        pkg.setPurchaseLimit(2);
        pkg.setLimitDimension(PackageEnum.LimitDimension.ACCOUNT_PACKAGE);
        when(virtualPackageRepository.detail(1L)).thenReturn(pkg);
        when(privilegeLevelApi.level(1L)).thenReturn(supplierLevel());
        when(packagePurchaseRecordApi.countPurchased(100L, AccountEnum.Identity.SUPPLIER, List.of(1L)))
                .thenReturn(1L);

        VirtualPackageRes res = virtualPackageDomain.saleDetail(1L, 100L, AccountEnum.Identity.SUPPLIER);

        assertEquals(PackageEnum.Type.SERVICE, res.getPackageType());
        assertEquals("企业服务一级", res.getLevelName());
        assertEquals(1, res.getLevelValue());
        assertEquals(8760, res.getBaseValidityHours());
        assertEquals(2, res.getPurchaseLimit());
        assertEquals(1L, res.getPurchasedCount());
        assertNull(res.getQuotaUnit());
        assertNull(res.getTotalQuota());
    }

    private VirtualPackageCreateReq createReq() {
        VirtualPackageCreateReq req = new VirtualPackageCreateReq();
        req.setPackageName("基础席位");
        req.setPackageType(PackageEnum.Type.SEAT);
        req.setBaseQuota(300L);
        req.setGiftQuota(0L);
        req.setPackagePrice(Money.of(19900L));
        req.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER, AccountEnum.Identity.CHANNEL,
                AccountEnum.Identity.SUPPLIER));
        req.setGiftValidityHours(48);
        req.setBaseValidityHours(24);
        req.setOriginalPriceDesc("限时特惠");
        req.setBenefitDescriptions(List.of("专属客服", "优先审核"));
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
        req.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER));
        return req;
    }

    private VirtualPackageCreateReq serviceCreateReq() {
        VirtualPackageCreateReq req = new VirtualPackageCreateReq();
        req.setPackageName("企业服务年包");
        req.setPackageType(PackageEnum.Type.SERVICE);
        req.setLevelId(1L);
        req.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER));
        req.setBaseValidityHours(8760);
        req.setPackagePrice(Money.of(99900L));
        req.setBenefitDescriptions(List.of("专属客服"));
        req.setSort(1);
        return req;
    }

    private VirtualPackageUpdateReq serviceUpdateReq() {
        VirtualPackageUpdateReq req = new VirtualPackageUpdateReq();
        req.setId(1L);
        req.setPackageName("企业服务年包");
        req.setPackageType(PackageEnum.Type.SERVICE);
        req.setLevelId(1L);
        req.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER));
        req.setBaseValidityHours(8760);
        req.setPackagePrice(Money.of(99900L));
        return req;
    }

    private VirtualPackageDTO servicePackage() {
        VirtualPackageDTO dto = new VirtualPackageDTO();
        dto.setId(1L);
        dto.setPackageCode("VP002");
        dto.setPackageName("企业服务年包");
        dto.setPackageType(PackageEnum.Type.SERVICE);
        dto.setLevelId(1L);
        dto.setPackagePrice(Money.of(99900L));
        dto.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER));
        dto.setBaseValidityHours(8760);
        dto.setState(CommonEnum.YesOrNo.YES);
        return dto;
    }

    private PrivilegeLevelDTO supplierLevel() {
        PrivilegeLevelDTO level = new PrivilegeLevelDTO();
        level.setId(1L);
        level.setClient(AccountEnum.Client.SUPPLIER);
        level.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
        level.setValue(1);
        level.setName("企业服务一级");
        level.setEnable(CommonEnum.YesOrNo.YES);
        return level;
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
        dto.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER));
        dto.setOriginalPriceDesc("限时特惠");
        dto.setBenefitDescriptions(List.of("专属客服", "优先审核"));
        dto.setBaseValidityHours(24);
        dto.setGiftValidityHours(48);
        dto.setState(CommonEnum.YesOrNo.YES);
        return dto;
    }
}
