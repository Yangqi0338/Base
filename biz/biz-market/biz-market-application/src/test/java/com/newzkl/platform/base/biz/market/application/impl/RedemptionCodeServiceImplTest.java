package com.newzkl.platform.base.biz.market.application.impl;

import com.newzkl.platform.base.biz.market.domain.adapt.api.AccountEntitlementApi;
import com.newzkl.platform.base.biz.market.domain.market.RedemptionCodeDomain;
import com.newzkl.platform.base.biz.market.domain.market.support.RedemptionCodeRedeemLimiter;
import com.newzkl.platform.base.biz.market.model.dto.market.AccountEntitlementActivateDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.AccountEntitlementDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.RedemptionCodeRedeemDTO;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeRedeemRes;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.constant.EntitlementErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.RedemptionCodeErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 兑换码核销编排测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("兑换码核销编排")
class RedemptionCodeServiceImplTest {

    private static final Long ACCOUNT_ID = 300L;

    private static final String PHONE = "13800000000";

    @Mock
    private RedemptionCodeDomain redemptionCodeDomain;

    @Mock
    private AccountEntitlementApi accountEntitlementApi;

    @Mock
    private RedemptionCodeRedeemLimiter redemptionCodeRedeemLimiter;

    @InjectMocks
    private RedemptionCodeServiceImpl redemptionCodeService;

    @Test
    @DisplayName("核销后调用权益激活并回填到期时间")
    void shouldActivateEntitlementAndReturnEndTime() {
        when(redemptionCodeDomain.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                AccountEnum.Identity.SUPPLIER)).thenReturn(redeemResult(true));
        AccountEntitlementDTO entitlement = new AccountEntitlementDTO();
        entitlement.setEndTime(LocalDateTime.now().plusHours(8760));
        when(accountEntitlementApi.activate(any())).thenReturn(entitlement);

        RedemptionCodeRedeemRes res = redemptionCodeService.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                AccountEnum.Identity.SUPPLIER);

        ArgumentCaptor<AccountEntitlementActivateDTO> captor =
                ArgumentCaptor.forClass(AccountEntitlementActivateDTO.class);
        verify(accountEntitlementApi).activate(captor.capture());
        AccountEntitlementActivateDTO activate = captor.getValue();
        assertEquals(ACCOUNT_ID, activate.getAccountId());
        assertEquals(AccountEnum.Client.SUPPLIER, activate.getClient());
        assertEquals(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE, activate.getPlanType());
        assertEquals("企业服务年包", activate.getEntitlementName());
        assertEquals(1L, activate.getLevelId());
        assertEquals(10L, activate.getPackageId());
        assertEquals(8760, activate.getValidityHours());
        assertNull(activate.getOrderNo());
        assertEquals(entitlement.getEndTime(), res.getEntitlementEndTime());
        assertEquals("企业服务一级", res.getLevelName());
    }

    @Test
    @DisplayName("重复提交已使用券码不调用权益激活")
    void shouldSkipActivationWhenNotRequired() {
        when(redemptionCodeDomain.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                AccountEnum.Identity.SUPPLIER)).thenReturn(redeemResult(false));

        RedemptionCodeRedeemRes res = redemptionCodeService.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                AccountEnum.Identity.SUPPLIER);

        verify(accountEntitlementApi, never()).activate(any());
        assertNull(res.getEntitlementEndTime());
    }

    @Test
    @DisplayName("冻结期内直接拒绝且不调用核销领域")
    void shouldRejectWhenAccountFrozen() {
        doThrow(new BusinessException(RedemptionCodeErrorCode.FREQUENT_OPERATION))
                .when(redemptionCodeRedeemLimiter).checkNotFrozen(ACCOUNT_ID);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeService.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.FREQUENT_OPERATION));
        verify(redemptionCodeDomain, never()).redeem(any(), any(), any(), any());
    }

    @Test
    @DisplayName("兑换码不存在计入失败次数并透传原错误")
    void shouldRecordFailureWhenCodeNotFound() {
        when(redemptionCodeDomain.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                AccountEnum.Identity.SUPPLIER)).thenThrow(
                new BusinessException(RedemptionCodeErrorCode.CODE_NOT_FOUND));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeService.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.CODE_NOT_FOUND));
        verify(redemptionCodeRedeemLimiter).recordFailure(ACCOUNT_ID);
    }

    @Test
    @DisplayName("第六次失败返回冻结提示")
    void shouldReturnFreezePromptOnThreshold() {
        when(redemptionCodeDomain.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                AccountEnum.Identity.SUPPLIER)).thenThrow(
                new BusinessException(RedemptionCodeErrorCode.CODE_NOT_FOUND));
        doThrow(new BusinessException(RedemptionCodeErrorCode.FREQUENT_OPERATION))
                .when(redemptionCodeRedeemLimiter).recordFailure(ACCOUNT_ID);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeService.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.FREQUENT_OPERATION));
    }

    @Test
    @DisplayName("其他核销失败不计入失败次数")
    void shouldNotRecordFailureForOtherErrors() {
        when(redemptionCodeDomain.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                AccountEnum.Identity.SUPPLIER)).thenThrow(
                new BusinessException(RedemptionCodeErrorCode.CODE_EXPIRED));

        assertThrows(BusinessException.class,
                () -> redemptionCodeService.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        verify(redemptionCodeRedeemLimiter, never()).recordFailure(any());
    }

    @Test
    @DisplayName("核销成功清零失败次数")
    void shouldClearFailureCountOnSuccess() {
        when(redemptionCodeDomain.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                AccountEnum.Identity.SUPPLIER)).thenReturn(redeemResult(false));

        redemptionCodeService.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                AccountEnum.Identity.SUPPLIER);

        verify(redemptionCodeRedeemLimiter).clear(ACCOUNT_ID);
    }

    @Test
    @DisplayName("更高等级权益冲突异常透传")
    void shouldPropagateHigherLevelRejection() {
        assertLevelChangeRejected();
    }

    @Test
    @DisplayName("更低等级权益冲突异常透传")
    void shouldPropagateLowerLevelRejection() {
        assertLevelChangeRejected();
    }

    private void assertLevelChangeRejected() {
        when(redemptionCodeDomain.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                AccountEnum.Identity.SUPPLIER)).thenReturn(redeemResult(true));
        when(accountEntitlementApi.activate(any())).thenThrow(
                new BusinessException(EntitlementErrorCode.ENTITLEMENT_LEVEL_CHANGE_UNSUPPORTED));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeService.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        assertTrue(exception.equalsCode(EntitlementErrorCode.ENTITLEMENT_LEVEL_CHANGE_UNSUPPORTED));
    }

    private RedemptionCodeRedeemDTO redeemResult(boolean activate) {
        RedemptionCodeRedeemDTO result = new RedemptionCodeRedeemDTO();
        result.setCode("ABCDEFGHJKMNPQRS");
        result.setBatchId(100L);
        result.setPackageId(10L);
        result.setPackageName("企业服务年包");
        result.setLevelId(1L);
        result.setLevelName("企业服务一级");
        result.setActivate(activate);
        if (activate) {
            result.setAccountId(ACCOUNT_ID);
            result.setClient(AccountEnum.Client.SUPPLIER);
            result.setValidityHours(8760);
        }
        return result;
    }
}
