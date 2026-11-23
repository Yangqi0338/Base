package com.newzkl.platform.base.biz.finance.application.provider;

import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.facade.model.PackagePurchaseCountRpcQuery;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 套餐购买记录只读契约测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("套餐购买记录只读契约")
class PackagePurchaseRecordProviderTest {

    private static final Long ACCOUNT_ID = 100L;

    @Mock
    private PackagePurchaseRecordDomain packagePurchaseRecordDomain;

    @InjectMocks
    private PackagePurchaseRecordProvider provider;

    @Test
    @DisplayName("供应商身份映射为财务客户类型并统计已购次数")
    void shouldCountPurchasedForSupplier() {
        PackagePurchaseCountRpcQuery query = query(AccountEnum.Identity.SUPPLIER);
        when(packagePurchaseRecordDomain.countPurchased(ACCOUNT_ID, PurseEnum.User.SUPPLIER, List.of(1L, 2L)))
                .thenReturn(3L);

        assertEquals(3L, provider.countPurchased(query));
        verify(packagePurchaseRecordDomain).countPurchased(ACCOUNT_ID, PurseEnum.User.SUPPLIER,
                List.of(1L, 2L));
    }

    @Test
    @DisplayName("未知身份返回0且不查购买记录")
    void shouldReturnZeroForUnknownIdentity() {
        PackagePurchaseCountRpcQuery query = query(null);

        assertEquals(0L, provider.countPurchased(query));
        verify(packagePurchaseRecordDomain, never()).countPurchased(ACCOUNT_ID, PurseEnum.User.SUPPLIER,
                List.of(1L, 2L));
    }

    private PackagePurchaseCountRpcQuery query(AccountEnum.Identity identity) {
        PackagePurchaseCountRpcQuery query = new PackagePurchaseCountRpcQuery();
        query.setAccountId(ACCOUNT_ID);
        query.setIdentity(identity);
        query.setPackageIds(List.of(1L, 2L));
        return query;
    }
}
