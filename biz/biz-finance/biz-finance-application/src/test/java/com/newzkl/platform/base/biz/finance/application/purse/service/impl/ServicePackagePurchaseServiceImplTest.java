package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementActivateRpcReq;
import com.newzkl.platform.base.biz.account.facade.model.AccountEntitlementRpcVO;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelRpcVO;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountEntitlementApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.VirtualPackageApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.model.pay.res.ServicePackageOrderInfo;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordReq;
import com.newzkl.platform.base.biz.finance.model.pay.res.TradeOrderInfoRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.ServicePackagePurchaseReq;
import com.newzkl.platform.base.biz.market.facade.model.VirtualPackageFacadeVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.constant.EntitlementErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.EntitlementEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 服务套餐购买应用服务测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("服务套餐购买")
class ServicePackagePurchaseServiceImplTest {

    private static final Long SUPPLIER_ID = 100L;
    private static final Long PACKAGE_ID = 1L;
    private static final Long LEVEL_ID = 1L;

    @Mock
    private AccountPurseDomain accountPurseDomain;

    @Mock
    private PaymentDomain paymentDomain;

    @Mock
    private VirtualPackageApi virtualPackageApi;

    @Mock
    private AccountEntitlementApi accountEntitlementApi;

    @Mock
    private PackagePurchaseRecordDomain packagePurchaseRecordDomain;

    @InjectMocks
    private ServicePackagePurchaseServiceImpl servicePackagePurchaseService;

    @Test
    @DisplayName("首次购买营销金支付并激活权益")
    void shouldPurchaseFirstTimeWithMarketing() {
        when(virtualPackageApi.getPackage(PACKAGE_ID)).thenReturn(servicePackage());
        when(accountEntitlementApi.level(LEVEL_ID)).thenReturn(level(CommonEnum.YesOrNo.YES));
        when(accountEntitlementApi.current(SUPPLIER_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(null);
        when(paymentDomain.saveOrderPayRecord(any(), any())).thenReturn("T1");
        when(paymentDomain.alterPayState("T1", null)).thenReturn(true);

        assertNull(servicePackagePurchaseService.purchase(req(PaymentEnum.PayType.MARKETING)));

        verify(accountPurseDomain).subAmount(any());
        ArgumentCaptor<AccountEntitlementActivateRpcReq> captor =
                ArgumentCaptor.forClass(AccountEntitlementActivateRpcReq.class);
        verify(accountEntitlementApi).activate(captor.capture());
        assertEquals(SUPPLIER_ID, captor.getValue().getAccountId());
        assertEquals("企业服务年包", captor.getValue().getEntitlementName());
        assertEquals(LEVEL_ID, captor.getValue().getLevelId());
        assertEquals(PACKAGE_ID, captor.getValue().getPackageId());
        assertEquals(8760, captor.getValue().getValidityHours());
        assertEquals("T1", captor.getValue().getOrderNo());
        PackagePurchaseRecordReq record = captureRecordSuccess();
        assertNotNull(record.getPurchaseNo());
        verify(packagePurchaseRecordDomain, never()).reserve(any());
    }

    @Test
    @DisplayName("同等级续费")
    void shouldRenewSameLevel() {
        when(virtualPackageApi.getPackage(PACKAGE_ID)).thenReturn(servicePackage());
        when(accountEntitlementApi.level(LEVEL_ID)).thenReturn(level(CommonEnum.YesOrNo.YES));
        when(accountEntitlementApi.current(SUPPLIER_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(current(LEVEL_ID));
        when(paymentDomain.saveOrderPayRecord(any(), any())).thenReturn("T2");
        when(paymentDomain.alterPayState("T2", null)).thenReturn(true);

        assertNull(servicePackagePurchaseService.purchase(req(PaymentEnum.PayType.MARKETING)));

        verify(accountEntitlementApi).activate(any());
    }

    @Test
    @DisplayName("不同等级拒绝且不落支付单")
    void shouldRejectDifferentLevel() {
        when(virtualPackageApi.getPackage(PACKAGE_ID)).thenReturn(servicePackage());
        when(accountEntitlementApi.level(LEVEL_ID)).thenReturn(level(CommonEnum.YesOrNo.YES));
        when(accountEntitlementApi.current(SUPPLIER_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(current(2L));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> servicePackagePurchaseService.purchase(req(PaymentEnum.PayType.MARKETING)));

        assertTrue(exception.equalsCode(EntitlementErrorCode.ENTITLEMENT_LEVEL_CHANGE_UNSUPPORTED));
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
        verify(accountEntitlementApi, never()).activate(any());
    }

    @Test
    @DisplayName("达到套餐限购次数拒绝")
    void shouldRejectWhenPurchaseLimitReached() {
        VirtualPackageFacadeVO limited = servicePackage();
        limited.setPurchaseLimit(1);
        limited.setLimitDimension(PackageEnum.LimitDimension.ACCOUNT_PACKAGE);
        when(virtualPackageApi.getPackage(PACKAGE_ID)).thenReturn(limited);
        when(accountEntitlementApi.level(LEVEL_ID)).thenReturn(level(CommonEnum.YesOrNo.YES));
        when(accountEntitlementApi.current(SUPPLIER_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(null);
        when(packagePurchaseRecordDomain.countPurchased(SUPPLIER_ID, PurseEnum.User.SUPPLIER,
                List.of(PACKAGE_ID))).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> servicePackagePurchaseService.purchase(req(PaymentEnum.PayType.MARKETING)));

        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_PURCHASE_LIMIT_EXCEEDED));
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
        verify(accountEntitlementApi, never()).activate(any());
        verify(packagePurchaseRecordDomain, never()).recordSuccess(any());
    }

    @Test
    @DisplayName("按套餐类型统计服务套餐限购")
    void shouldCountPurchaseLimitByPackageType() {
        VirtualPackageFacadeVO limited = servicePackage();
        limited.setPurchaseLimit(2);
        limited.setLimitDimension(PackageEnum.LimitDimension.ACCOUNT_TYPE);
        when(virtualPackageApi.getPackage(PACKAGE_ID)).thenReturn(limited);
        when(accountEntitlementApi.level(LEVEL_ID)).thenReturn(level(CommonEnum.YesOrNo.YES));
        when(accountEntitlementApi.current(SUPPLIER_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(null);
        when(virtualPackageApi.listPackageIds(PackageEnum.Type.SERVICE)).thenReturn(List.of(1L, 2L));
        when(packagePurchaseRecordDomain.countPurchased(SUPPLIER_ID, PurseEnum.User.SUPPLIER,
                List.of(1L, 2L))).thenReturn(2L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> servicePackagePurchaseService.purchase(req(PaymentEnum.PayType.MARKETING)));

        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_PURCHASE_LIMIT_EXCEEDED));
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
    }

    @Test
    @DisplayName("未达到限购次数允许购买")
    void shouldAllowPurchaseBelowPurchaseLimit() {
        VirtualPackageFacadeVO limited = servicePackage();
        limited.setPurchaseLimit(2);
        limited.setLimitDimension(PackageEnum.LimitDimension.ACCOUNT_PACKAGE);
        when(virtualPackageApi.getPackage(PACKAGE_ID)).thenReturn(limited);
        when(accountEntitlementApi.level(LEVEL_ID)).thenReturn(level(CommonEnum.YesOrNo.YES));
        when(accountEntitlementApi.current(SUPPLIER_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(null);
        when(packagePurchaseRecordDomain.countPurchased(SUPPLIER_ID, PurseEnum.User.SUPPLIER,
                List.of(PACKAGE_ID))).thenReturn(1L);
        when(paymentDomain.saveOrderPayRecord(any(), any())).thenReturn("T1");
        when(paymentDomain.alterPayState("T1", null)).thenReturn(true);

        assertNull(servicePackagePurchaseService.purchase(req(PaymentEnum.PayType.MARKETING)));

        verify(accountEntitlementApi).activate(any());
        verify(packagePurchaseRecordDomain).recordSuccess(any());
    }

    @Test
    @DisplayName("非服务套餐拒绝")
    void shouldRejectNonServicePackage() {
        VirtualPackageFacadeVO seat = servicePackage();
        seat.setPackageType(PackageEnum.Type.SEAT);
        when(virtualPackageApi.getPackage(PACKAGE_ID)).thenReturn(seat);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> servicePackagePurchaseService.purchase(req(PaymentEnum.PayType.MARKETING)));

        assertTrue(exception.equalsCode(BaseErrorCode.PARAM));
    }

    @Test
    @DisplayName("套餐不可售拒绝")
    void shouldRejectNotSalePackage() {
        VirtualPackageFacadeVO disabled = servicePackage();
        disabled.setState(CommonEnum.YesOrNo.NO);
        when(virtualPackageApi.getPackage(PACKAGE_ID)).thenReturn(disabled);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> servicePackagePurchaseService.purchase(req(PaymentEnum.PayType.MARKETING)));

        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_NOT_SALE));
    }

    @Test
    @DisplayName("等级未启用拒绝")
    void shouldRejectDisabledLevel() {
        when(virtualPackageApi.getPackage(PACKAGE_ID)).thenReturn(servicePackage());
        when(accountEntitlementApi.level(LEVEL_ID)).thenReturn(level(CommonEnum.YesOrNo.NO));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> servicePackagePurchaseService.purchase(req(PaymentEnum.PayType.MARKETING)));

        assertTrue(exception.equalsCode(EntitlementErrorCode.ENTITLEMENT_LEVEL_DISABLED));
    }

    @Test
    @DisplayName("三方支付返回支付入参")
    void shouldReturnOrderPayForTripartite() {
        when(virtualPackageApi.getPackage(PACKAGE_ID)).thenReturn(servicePackage());
        when(accountEntitlementApi.level(LEVEL_ID)).thenReturn(level(CommonEnum.YesOrNo.YES));
        when(accountEntitlementApi.current(SUPPLIER_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(null);

        OrderPayReq orderPayReq = servicePackagePurchaseService.purchase(req(PaymentEnum.PayType.WX));

        assertEquals(EarningsEnum.ConsumeType.SERVICE_PACKAGE, orderPayReq.getConsumeType());
        assertEquals(Money.of(99900L), orderPayReq.getPayAmount());
        ServicePackageOrderInfo orderInfo = JSONUtil.toBean(orderPayReq.getOrderInfo(),
                ServicePackageOrderInfo.class);
        assertEquals(PACKAGE_ID, orderInfo.getPackageId());
        assertEquals(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE, orderInfo.getPlanType());
        assertEquals(AccountEnum.Client.SUPPLIER, orderInfo.getClient());
        assertNotNull(orderInfo.getPurchaseNo());
        assertEquals(orderPayReq.getOrderNo(), orderInfo.getPurchaseNo());
        verify(packagePurchaseRecordDomain).reserve(any());
        verify(packagePurchaseRecordDomain, never()).recordSuccess(any());
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
    }

    @Test
    @DisplayName("免费套餐直接激活且不落支付单")
    void shouldActivateFreePackage() {
        VirtualPackageFacadeVO free = servicePackage();
        free.setPackagePrice(Money.ZERO);
        when(virtualPackageApi.getPackage(PACKAGE_ID)).thenReturn(free);
        when(accountEntitlementApi.level(LEVEL_ID)).thenReturn(level(CommonEnum.YesOrNo.YES));
        when(accountEntitlementApi.current(SUPPLIER_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(null);

        assertNull(servicePackagePurchaseService.purchase(req(PaymentEnum.PayType.MARKETING)));

        ArgumentCaptor<AccountEntitlementActivateRpcReq> captor =
                ArgumentCaptor.forClass(AccountEntitlementActivateRpcReq.class);
        verify(accountEntitlementApi).activate(captor.capture());
        assertNull(captor.getValue().getOrderNo());
        PackagePurchaseRecordReq record = captureRecordSuccess();
        assertEquals(PackageEnum.Type.SERVICE, record.getPackageType());
        assertEquals(Money.ZERO, record.getPurchasePrice());
        verify(packagePurchaseRecordDomain, never()).reserve(any());
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
    }

    @Test
    @DisplayName("缺少基础有效期拒绝")
    void shouldRejectInvalidValidity() {
        VirtualPackageFacadeVO invalid = servicePackage();
        invalid.setBaseValidityHours(null);
        when(virtualPackageApi.getPackage(PACKAGE_ID)).thenReturn(invalid);
        when(accountEntitlementApi.level(LEVEL_ID)).thenReturn(level(CommonEnum.YesOrNo.YES));
        when(accountEntitlementApi.current(SUPPLIER_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> servicePackagePurchaseService.purchase(req(PaymentEnum.PayType.MARKETING)));

        assertTrue(exception.equalsCode(EntitlementErrorCode.ENTITLEMENT_VALIDITY_INVALID));
    }

    @Test
    @DisplayName("支付回调按当前套餐配置激活")
    void shouldActivateFromPay() {
        when(virtualPackageApi.getPackage(PACKAGE_ID)).thenReturn(servicePackage());

        servicePackagePurchaseService.activateFromPay(tradeOrder());

        ArgumentCaptor<AccountEntitlementActivateRpcReq> captor =
                ArgumentCaptor.forClass(AccountEntitlementActivateRpcReq.class);
        verify(accountEntitlementApi).activate(captor.capture());
        assertEquals(PACKAGE_ID, captor.getValue().getPackageId());
        assertEquals("企业服务年包", captor.getValue().getEntitlementName());
        assertEquals("T9", captor.getValue().getOrderNo());
        assertEquals(8760, captor.getValue().getValidityHours());
        verify(packagePurchaseRecordDomain).confirmSuccess("PN-9");
    }

    @Test
    @DisplayName("回调激活被拒绝时保持支付成功")
    void shouldSwallowActivationFailureOnPayCallback() {
        when(virtualPackageApi.getPackage(PACKAGE_ID)).thenReturn(servicePackage());
        when(accountEntitlementApi.activate(any()))
                .thenThrow(new BusinessException(EntitlementErrorCode.ENTITLEMENT_LEVEL_CHANGE_UNSUPPORTED));

        assertDoesNotThrow(() -> servicePackagePurchaseService.activateFromPay(tradeOrder()));
        verify(packagePurchaseRecordDomain).close("PN-9");
    }

    private PackagePurchaseRecordReq captureRecordSuccess() {
        ArgumentCaptor<PackagePurchaseRecordReq> captor = ArgumentCaptor.forClass(PackagePurchaseRecordReq.class);
        verify(packagePurchaseRecordDomain).recordSuccess(captor.capture());
        return captor.getValue();
    }

    private ServicePackagePurchaseReq req(PaymentEnum.PayType payType) {
        ServicePackagePurchaseReq req = new ServicePackagePurchaseReq();
        req.setSupplierId(SUPPLIER_ID);
        req.setPackageId(PACKAGE_ID);
        req.setPayType(payType);
        return req;
    }

    private VirtualPackageFacadeVO servicePackage() {
        VirtualPackageFacadeVO servicePackage = new VirtualPackageFacadeVO();
        servicePackage.setId(PACKAGE_ID);
        servicePackage.setPackageName("企业服务年包");
        servicePackage.setPackageType(PackageEnum.Type.SERVICE);
        servicePackage.setLevelId(LEVEL_ID);
        servicePackage.setPackagePrice(Money.of(99900L));
        servicePackage.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER));
        servicePackage.setBaseValidityHours(8760);
        servicePackage.setState(CommonEnum.YesOrNo.YES);
        return servicePackage;
    }

    private PrivilegeLevelRpcVO level(CommonEnum.YesOrNo enable) {
        PrivilegeLevelRpcVO level = new PrivilegeLevelRpcVO();
        level.setId(LEVEL_ID);
        level.setClient(AccountEnum.Client.SUPPLIER);
        level.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
        level.setEnable(enable);
        return level;
    }

    private AccountEntitlementRpcVO current(Long levelId) {
        AccountEntitlementRpcVO current = new AccountEntitlementRpcVO();
        current.setLevelId(levelId);
        current.setEndTime(LocalDateTime.now().plusDays(10));
        current.setState(EntitlementEnum.State.ACTIVE);
        return current;
    }

    private TradeOrderInfoRes tradeOrder() {
        ServicePackageOrderInfo orderInfo = new ServicePackageOrderInfo();
        orderInfo.setPackageId(PACKAGE_ID);
        orderInfo.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
        orderInfo.setClient(AccountEnum.Client.SUPPLIER);
        orderInfo.setPurchaseNo("PN-9");

        TradeOrderInfoRes tradeOrder = new TradeOrderInfoRes();
        tradeOrder.setTradeNo("T9");
        tradeOrder.setAccountId(SUPPLIER_ID);
        tradeOrder.setConsumeType(EarningsEnum.ConsumeType.SERVICE_PACKAGE);
        tradeOrder.setOrderInfo(JSONUtil.toJsonStr(orderInfo));
        return tradeOrder;
    }
}
