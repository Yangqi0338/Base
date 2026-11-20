package com.newzkl.platform.base.biz.market.application;

import com.newzkl.platform.base.biz.market.domain.market.VirtualPackageDomain;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageFacadeVO;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageTypeRpcQuery;
import com.newzkl.platform.base.biz.market.model.dto.market.VirtualPackageDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * 通用套餐对外契约实现测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("通用套餐对外契约")
class VirtualPackageProviderTest {

    @Mock
    private VirtualPackageDomain virtualPackageDomain;

    @InjectMocks
    private VirtualPackageProvider virtualPackageProvider;

    @Test
    @DisplayName("读取套餐购买快照")
    void shouldMapPackageSnapshot() {
        when(virtualPackageDomain.get(1L)).thenReturn(seatPackage());
        VirtualPackageRpcQuery query = new VirtualPackageRpcQuery();
        query.setPackageId(1L);

        VirtualPackageFacadeVO snapshot = virtualPackageProvider.getPackage(query);

        assertEquals(1L, snapshot.getId());
        assertEquals("基础席位", snapshot.getPackageName());
        assertEquals(PackageEnum.Type.SEAT, snapshot.getPackageType());
        assertEquals(300L, snapshot.getBaseQuota());
        assertEquals(20L, snapshot.getGiftQuota());
        assertEquals(Money.of(19900L), snapshot.getPackagePrice());
        assertEquals(List.of(AccountEnum.Identity.SUPPLIER), snapshot.getSaleScope());
        assertEquals(2, snapshot.getPurchaseLimit());
        assertEquals(PackageEnum.LimitDimension.ACCOUNT_PACKAGE, snapshot.getLimitDimension());
        assertEquals(24, snapshot.getBaseValidityHours());
        assertEquals(48, snapshot.getGiftValidityHours());
        assertEquals(CommonEnum.YesOrNo.YES, snapshot.getState());
    }

    @Test
    @DisplayName("套餐不存在时透传业务异常")
    void shouldPropagateNotFound() {
        when(virtualPackageDomain.get(9L)).thenThrow(new BusinessException(PackageErrorCode.PACKAGE_NOT_FOUND));
        VirtualPackageRpcQuery query = new VirtualPackageRpcQuery();
        query.setPackageId(9L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> virtualPackageProvider.getPackage(query));
        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_NOT_FOUND));
    }

    @Test
    @DisplayName("按类型查询套餐主键")
    void shouldListPackageIds() {
        when(virtualPackageDomain.listPackageIds(PackageEnum.Type.SEAT)).thenReturn(List.of(1L, 2L));
        VirtualPackageTypeRpcQuery query = new VirtualPackageTypeRpcQuery();
        query.setPackageType(PackageEnum.Type.SEAT);

        assertEquals(List.of(1L, 2L), virtualPackageProvider.listPackageIds(query));
    }

    @Test
    @DisplayName("服务套餐快照带等级ID")
    void shouldMapServiceLevelId() {
        VirtualPackageDTO service = new VirtualPackageDTO();
        service.setId(2L);
        service.setPackageName("企业服务年包");
        service.setPackageType(PackageEnum.Type.SERVICE);
        service.setLevelId(1L);
        service.setState(CommonEnum.YesOrNo.YES);
        when(virtualPackageDomain.get(2L)).thenReturn(service);
        VirtualPackageRpcQuery query = new VirtualPackageRpcQuery();
        query.setPackageId(2L);

        VirtualPackageFacadeVO snapshot = virtualPackageProvider.getPackage(query);

        assertEquals(PackageEnum.Type.SERVICE, snapshot.getPackageType());
        assertEquals(1L, snapshot.getLevelId());
    }

    private VirtualPackageDTO seatPackage() {
        VirtualPackageDTO dto = new VirtualPackageDTO();
        dto.setId(1L);
        dto.setPackageName("基础席位");
        dto.setPackageType(PackageEnum.Type.SEAT);
        dto.setBaseQuota(300L);
        dto.setGiftQuota(20L);
        dto.setPackagePrice(Money.of(19900L));
        dto.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER));
        dto.setPurchaseLimit(2);
        dto.setLimitDimension(PackageEnum.LimitDimension.ACCOUNT_PACKAGE);
        dto.setBaseValidityHours(24);
        dto.setGiftValidityHours(48);
        dto.setState(CommonEnum.YesOrNo.YES);
        return dto;
    }
}
