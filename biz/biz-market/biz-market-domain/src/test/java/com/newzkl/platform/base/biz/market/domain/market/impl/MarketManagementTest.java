package com.newzkl.platform.base.biz.market.domain.market.impl;

import com.newzkl.platform.base.biz.market.domain.adapt.repository.MarketRepository;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketChannelRelationDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketDTO;
import com.newzkl.platform.base.biz.market.model.req.market.ClientBindMarketReq;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.auth.TenantChannelPolicy;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum.MarketTypeEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.springframework.test.util.ReflectionTestUtils;

import static com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum.MarketTypeEnum.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

/** 市场管理按部署侧和目标渠道身份隔离。 */
class MarketManagementTest {
    private static final Long MARKET = 10L;
    private static final Long INTERNAL = 20L;
    private static final Long TENANT = 30L;
    private final MarketRepository repository = mock(MarketRepository.class);
    private final MarketDomainImpl domain = new MarketDomainImpl(repository, null, null);

    private void usePlatform() {
        ReflectionTestUtils.setField(domain, "tenantChannelPolicy", (TenantChannelPolicy) TENANT::equals);
    }

    private MarketDTO market(Long id, MarketTypeEnum type) {
        MarketDTO dto = new MarketDTO();
        dto.setId(id);
        dto.setMarketType(type);
        return dto;
    }

    private ClientBindMarketReq bind(Long channelId) {
        ClientBindMarketReq req = new ClientBindMarketReq();
        req.setMarketId(MARKET);
        req.setUserId(channelId);
        return req;
    }

    @Test
    void absentPolicyDefaultsToGeneralAndAllowsInternalBinding() {
        MarketDTO dto = market(null, null);
        domain.saveMarket(dto);
        assertEquals(GENERAL, dto.getMarketType());
        verify(repository).saveMarket(dto);
        when(repository.queryMarket(MARKET)).thenReturn(market(MARKET, GENERAL));
        domain.appChannelBindMarket(bind(INTERNAL));
        verify(repository).createMarketBind(argThat(row -> INTERNAL.equals(row.getUserId())));
        verify(repository).alterMarketData(any());
    }

    @ParameterizedTest
    @EnumSource(value = MarketTypeEnum.class, names = {"EXCLUSIVE", "AUTHORIZED"})
    void absentPolicyRejectsRestrictedMarkets(MarketTypeEnum type) {
        when(repository.queryMarket(MARKET)).thenReturn(market(MARKET, type));
        assertThrows(BusinessException.class, () -> domain.saveMarket(market(null, type)));
        assertThrows(BusinessException.class, () -> domain.updateMarket(market(MARKET, null)));
        assertThrows(BusinessException.class, () -> domain.appChannelBindMarket(bind(TENANT)));
        verify(repository, never()).saveMarket(any());
        verify(repository, never()).updateMarket(any());
        verify(repository, never()).queryAccountIsBindMarket(any());
    }

    @ParameterizedTest
    @EnumSource(value = MarketTypeEnum.class, names = {"GENERAL", "SPECIAL", "AUTHORIZED"})
    void saveWithIdUpdatesWithoutChangingType(MarketTypeEnum type) {
        usePlatform();
        MarketDTO created = market(null, type);
        domain.saveMarket(created);
        verify(repository).saveMarket(created);
        when(repository.queryMarket(MARKET)).thenReturn(market(MARKET, type));
        MarketDTO edit = market(MARKET, null);
        domain.saveMarket(edit);
        assertEquals(type, edit.getMarketType());
        verify(repository).updateMarket(edit);
        verify(repository, never()).saveMarket(same(edit));
        assertThrows(BusinessException.class, () -> domain.updateMarket(market(MARKET, type == GENERAL ? AUTHORIZED : GENERAL)));
        verify(repository).updateMarket(any());
    }

    @Test
    void exclusiveCannotBeManagedManuallyEvenOnPlatform() {
        usePlatform();
        when(repository.queryMarket(MARKET)).thenReturn(market(MARKET, EXCLUSIVE));
        assertThrows(BusinessException.class, () -> domain.saveMarket(market(null, EXCLUSIVE)));
        assertThrows(BusinessException.class, () -> domain.saveMarket(market(MARKET, GENERAL)));
        assertThrows(BusinessException.class, () -> domain.updateMarket(market(MARKET, null)));
        assertThrows(BusinessException.class, () -> domain.appChannelBindMarket(bind(TENANT)));
        verify(repository, never()).saveMarket(any());
        verify(repository, never()).updateMarket(any());
        verify(repository, never()).queryAccountIsBindMarket(any());
    }

    @Test
    void missingOrHiddenMarketCannotBeEditedOrBound() {
        assertThrows(BusinessException.class, () -> domain.saveMarket(market(MARKET, GENERAL)));
        assertThrows(BusinessException.class, () -> domain.appChannelBindMarket(bind(INTERNAL)));
        verify(repository, never()).queryAccountIsBindMarket(any());
    }

    @ParameterizedTest
    @NullSource
    @EnumSource(value = MarketTypeEnum.class, names = {"GENERAL", "AUTHORIZED"})
    void platformChecksTargetBeforeCreatingOrUpdatingBinding(MarketTypeEnum type) {
        usePlatform();
        when(repository.queryMarket(MARKET)).thenReturn(market(MARKET, type));
        Long allowed = type == AUTHORIZED ? TENANT : INTERNAL;
        Long rejected = type == AUTHORIZED ? INTERNAL : TENANT;
        assertThrows(BusinessException.class, () -> domain.appChannelBindMarket(bind(rejected)));
        verify(repository, never()).queryAccountIsBindMarket(any());
        domain.appChannelBindMarket(bind(allowed));
        verify(repository).createMarketBind(argThat(row -> allowed.equals(row.getUserId())));
        MarketChannelRelationDTO existing = new MarketChannelRelationDTO();
        existing.setId(50L);
        when(repository.queryAccountIsBindMarket(any())).thenReturn(existing);
        assertEquals(50L, domain.appChannelBindMarket(bind(allowed)));
        verify(repository).updateMarketBind(any());
        verify(repository).alterMarketData(any());
    }

    @Test
    void onlyPlatformTenantCanReceiveNewExclusiveMarket() {
        assertThrows(BusinessException.class, () -> domain.createExclusiveMarket(new MarketDTO(), TENANT));
        usePlatform();
        assertThrows(BusinessException.class, () -> domain.createExclusiveMarket(new MarketDTO(), INTERNAL));
        assertThrows(BusinessException.class, () -> domain.createExclusiveMarket(market(MARKET, GENERAL), TENANT));
        verifyNoInteractions(repository);

        MarketDTO created = new MarketDTO();
        doAnswer(invocation -> {
            created.setId(MARKET);
            return null;
        }).when(repository).saveMarket(created);
        assertEquals(MARKET, domain.createExclusiveMarket(created, TENANT));
        assertEquals(EXCLUSIVE, created.getMarketType());
        assertEquals(1, created.getSubBindNum());
        verify(repository).createMarketBind(argThat(row -> MARKET.equals(row.getMarketId()) && TENANT.equals(row.getUserId())));
        verify(repository, never()).alterMarketData(any());
    }

    @Test
    void absentPolicyAllowsEditingLegacyGeneralMarket() {
        when(repository.queryMarket(MARKET)).thenReturn(market(MARKET, null));
        MarketDTO edit = market(MARKET, null);
        domain.saveMarket(edit);
        assertEquals(GENERAL, edit.getMarketType());
        verify(repository).updateMarket(edit);
    }

    @Test
    void absentPolicyAllowsOnlyExistingSpecialMarkets() {
        assertThrows(BusinessException.class, () -> domain.saveMarket(market(null, SPECIAL)));
        verify(repository, never()).saveMarket(any());
        when(repository.queryMarket(MARKET)).thenReturn(market(MARKET, SPECIAL));
        MarketDTO edit = market(MARKET, null);
        domain.saveMarket(edit);
        assertEquals(SPECIAL, edit.getMarketType());
        verify(repository).updateMarket(edit);
        domain.appChannelBindMarket(bind(INTERNAL));
        verify(repository).createMarketBind(any());
    }
}
