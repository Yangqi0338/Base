package com.newzkl.platform.base.biz.store.application.service.impl;

import com.newzkl.platform.base.biz.store.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsSeatBalanceInfo;
import com.newzkl.platform.base.biz.store.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreCategoryRepository;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreAccountDomain;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.model.dto.StoreBankAccountDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 门店详情富化测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("门店详情-资料与指标富化")
class StoreServiceImplStoreDetailTest {

    private static final Long STORE_ID = 9L;
    private static final Long CHANNEL_ID = 100L;
    private static final Long OTHER_ACCOUNT_ID = 200L;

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
    @DisplayName("详情补齐账号资料、自营标识、在售商品数与采购金余额")
    void store_shouldEnrichDetailFields() {
        LocalDateTime loginTime = LocalDateTime.of(2026, 11, 12, 15, 35, 29);
        when(storeDomain.store(STORE_ID)).thenReturn(storeDTO(STORE_ID, CHANNEL_ID));
        when(userFollowApi.countFollower(STORE_ID)).thenReturn(2);
        when(storeAccountDomain.storeAccountCount(List.of(STORE_ID))).thenReturn(Map.of(STORE_ID, 5));
        GoodsSeatBalanceInfo seatInfo = new GoodsSeatBalanceInfo();
        seatInfo.setTotal(50);
        seatInfo.setLeft(10);
        when(goodsSeatApi.queryChannelGoodsSeat(CHANNEL_ID)).thenReturn(seatInfo);
        AccountInfo account = new AccountInfo();
        account.setPhone("13166662212");
        account.setLastLoginTime(loginTime);
        when(accountApi.queryAccountsByIds(List.of(CHANNEL_ID))).thenReturn(Map.of(CHANNEL_ID, account));
        when(purseApi.queryChannelPurchaseBalance(CHANNEL_ID)).thenReturn(Money.of("300"));
        when(purseApi.queryStoreBankAccount(CHANNEL_ID)).thenReturn(bankAccountDTO());
        when(storeGoodsRepository.queryDistributionsList(any(StoreGoodsQuery.class))).thenReturn(List.of(
                goodsRow(STORE_ID, 11L), goodsRow(STORE_ID, 11L), goodsRow(STORE_ID, 12L)));

        StoreRes result;
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(CHANNEL_ID);
            result = storeService.store(STORE_ID);
        }

        assertNotNull(result);
        assertEquals("13166662212", result.getPhone());
        assertEquals(loginTime, result.getLastLoginTime());
        assertTrue(result.getSelfOperated());
        assertEquals(2, result.getListedGoodsCount());
        assertEquals(Money.of("300"), result.getPurchaseBalance());
        assertEquals("622200001234", result.getBankNo());
        assertEquals(PurseEnum.TripartitePurchaseStatus.NORMAL, result.getUserStatus());
        assertEquals("测试主体", result.getAccountName());
        assertEquals(50, result.getGoodsSlot());
        assertEquals(10, result.getLeftGoodsSlot());
        assertEquals(5, result.getTotalCustomers());
        assertEquals(2, result.getFanNumber());
        ArgumentCaptor<StoreGoodsQuery> goodsCaptor = ArgumentCaptor.forClass(StoreGoodsQuery.class);
        verify(storeGoodsRepository).queryDistributionsList(goodsCaptor.capture());
        assertEquals(StoreGoodsEnum.Type.SPU, goodsCaptor.getValue().getDataType());
        assertEquals(List.of(StoreGoodsEnum.State.LISTED), goodsCaptor.getValue().getStateList());
        assertEquals(List.of(STORE_ID), goodsCaptor.getValue().getStoreIds());
    }

    @Test
    @DisplayName("门店渠道商ID为空时按门店ID关联账号与钱包")
    void store_shouldFallbackToStoreIdWhenChannelIdAbsent() {
        when(storeDomain.store(STORE_ID)).thenReturn(storeDTO(STORE_ID, null));
        when(userFollowApi.countFollower(STORE_ID)).thenReturn(0);
        when(storeAccountDomain.storeAccountCount(List.of(STORE_ID))).thenReturn(Map.of());
        GoodsSeatBalanceInfo seatInfo = new GoodsSeatBalanceInfo();
        seatInfo.setTotal(1);
        seatInfo.setLeft(1);
        when(goodsSeatApi.queryChannelGoodsSeat(STORE_ID)).thenReturn(seatInfo);
        AccountInfo account = new AccountInfo();
        account.setPhone("13166662212");
        when(accountApi.queryAccountsByIds(List.of(STORE_ID))).thenReturn(Map.of(STORE_ID, account));
        when(purseApi.queryChannelPurchaseBalance(STORE_ID)).thenReturn(Money.of("300"));
        when(purseApi.queryStoreBankAccount(STORE_ID)).thenReturn(bankAccountDTO());
        when(storeGoodsRepository.queryDistributionsList(any(StoreGoodsQuery.class))).thenReturn(List.of());

        StoreRes result;
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(STORE_ID);
            result = storeService.store(STORE_ID);
        }

        assertNotNull(result);
        assertEquals("13166662212", result.getPhone());
        assertTrue(result.getSelfOperated());
        assertEquals(Money.of("300"), result.getPurchaseBalance());
        assertEquals("622200001234", result.getBankNo());
        assertEquals(PurseEnum.TripartitePurchaseStatus.NORMAL, result.getUserStatus());
        assertEquals("测试主体", result.getAccountName());
        assertEquals(0, result.getListedGoodsCount());
        verify(goodsSeatApi).queryChannelGoodsSeat(STORE_ID);
        verify(accountApi).queryAccountsByIds(List.of(STORE_ID));
        verify(purseApi).queryChannelPurchaseBalance(STORE_ID);
        verify(purseApi).queryStoreBankAccount(STORE_ID);
    }

    @Test
    @DisplayName("账号缺失且无统计时返回默认值与未登录非自营")
    void store_shouldReturnDefaultsWhenAccountAndStatsAbsent() {
        when(storeDomain.store(STORE_ID)).thenReturn(storeDTO(STORE_ID, CHANNEL_ID));
        when(userFollowApi.countFollower(STORE_ID)).thenReturn(0);
        when(storeAccountDomain.storeAccountCount(List.of(STORE_ID))).thenReturn(Map.of());
        GoodsSeatBalanceInfo seatInfo = new GoodsSeatBalanceInfo();
        seatInfo.setTotal(0);
        seatInfo.setLeft(0);
        when(goodsSeatApi.queryChannelGoodsSeat(CHANNEL_ID)).thenReturn(seatInfo);
        when(accountApi.queryAccountsByIds(anyList())).thenReturn(Map.of());
        when(purseApi.queryChannelPurchaseBalance(CHANNEL_ID)).thenReturn(Money.ZERO);
        when(storeGoodsRepository.queryDistributionsList(any(StoreGoodsQuery.class))).thenReturn(List.of());

        StoreRes result;
        try (MockedStatic<SecurityUtils> security = Mockito.mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::getAccountId).thenReturn(OTHER_ACCOUNT_ID);
            result = storeService.store(STORE_ID);
        }

        assertNotNull(result);
        assertNull(result.getPhone());
        assertNull(result.getLastLoginTime());
        assertFalse(result.getSelfOperated());
        assertEquals(0, result.getListedGoodsCount());
        assertEquals(Money.ZERO, result.getPurchaseBalance());
        assertNull(result.getBankNo());
        assertNull(result.getUserStatus());
        assertNull(result.getAccountName());
        assertEquals(0, result.getTotalCustomers());
    }

    private StoreBankAccountDTO bankAccountDTO() {
        StoreBankAccountDTO bankAccount = new StoreBankAccountDTO();
        bankAccount.setBankNo("622200001234");
        bankAccount.setUserStatus(PurseEnum.TripartitePurchaseStatus.NORMAL);
        bankAccount.setAccountName("测试主体");
        return bankAccount;
    }

    private StoreDTO storeDTO(Long id, Long channelId) {
        StoreDTO dto = new StoreDTO();
        dto.setId(id);
        dto.setName("测试门店");
        dto.setChannelId(channelId);
        return dto;
    }

    private StoreGoodsDTO goodsRow(Long storeId, Long spuId) {
        StoreGoodsDTO row = new StoreGoodsDTO();
        row.setStoreId(storeId);
        row.setSpuId(spuId);
        return row;
    }
}
