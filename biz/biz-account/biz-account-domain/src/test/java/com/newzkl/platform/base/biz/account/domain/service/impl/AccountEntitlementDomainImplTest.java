package com.newzkl.platform.base.biz.account.domain.service.impl;

import com.newzkl.platform.base.biz.account.domain.repository.AccountEntitlementRepository;
import com.newzkl.platform.base.biz.account.domain.repository.LevelRepository;
import com.newzkl.platform.base.biz.account.model.entitlement.req.EntitlementActivateReq;
import com.newzkl.platform.base.biz.account.model.entitlement.vo.EntitlementVO;
import com.newzkl.platform.base.biz.account.model.level.req.LevelQuery;
import com.newzkl.platform.base.biz.account.model.level.vo.LevelVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.model.constant.EntitlementErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.EntitlementEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 账号权益领域服务测试
 *
 * <p>覆盖首次激活、同等级续费、升降级拒绝、过期重激活、等级校验与生效判断</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("账号权益领域服务")
class AccountEntitlementDomainImplTest {

    private static final Long ACCOUNT_ID = 100L;

    @Mock
    private AccountEntitlementRepository entitlementRepository;

    @Mock
    private LevelRepository levelRepository;

    @InjectMocks
    private AccountEntitlementDomainImpl entitlementDomain;

    @Test
    @DisplayName("无权益时首次激活")
    void shouldActivateFirstTime() {
        stubLevels(Map.of(1L, level(1L, 1)));
        when(entitlementRepository.save(any())).thenReturn(1L);
        LocalDateTime before = LocalDateTime.now();

        entitlementDomain.activate(req(1L, 8760));

        ArgumentCaptor<EntitlementVO> captor = ArgumentCaptor.forClass(EntitlementVO.class);
        verify(entitlementRepository).save(captor.capture());
        EntitlementVO saved = captor.getValue();
        assertEquals(EntitlementEnum.State.ACTIVE, saved.getState());
        assertEquals("企业服务年包", saved.getEntitlementName());
        assertEquals(1L, saved.getLevelId());
        assertEquals(200L, saved.getPackageId());
        assertEquals("PAY001", saved.getOrderNo());
        assertFalse(saved.getStartTime().isBefore(before));
        assertEquals(saved.getStartTime().plusHours(8760), saved.getEndTime());
    }

    @Test
    @DisplayName("同等级续费顺延到期时间")
    void shouldRenewSameLevel() {
        LocalDateTime originalEnd = LocalDateTime.now().plusDays(10);
        EntitlementVO existing = existing(2L, originalEnd);
        when(entitlementRepository.detail(ACCOUNT_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(existing);
        stubLevels(Map.of(2L, level(2L, 2)));
        when(entitlementRepository.save(any())).thenReturn(1L);

        entitlementDomain.activate(req(2L, 720));

        ArgumentCaptor<EntitlementVO> captor = ArgumentCaptor.forClass(EntitlementVO.class);
        verify(entitlementRepository).save(captor.capture());
        EntitlementVO saved = captor.getValue();
        assertEquals(1L, saved.getId());
        assertEquals(existing.getStartTime(), saved.getStartTime());
        assertEquals(originalEnd.plusHours(720), saved.getEndTime());
        assertEquals(EntitlementEnum.State.ACTIVE, saved.getState());
    }

    @Test
    @DisplayName("更高等级拒绝变更")
    void shouldRejectHigherLevel() {
        EntitlementVO existing = existing(1L, LocalDateTime.now().plusDays(10));
        when(entitlementRepository.detail(ACCOUNT_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(existing);
        stubLevels(Map.of(1L, level(1L, 1), 2L, level(2L, 2)));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> entitlementDomain.activate(req(2L, 720)));

        assertTrue(exception.equalsCode(EntitlementErrorCode.ENTITLEMENT_LEVEL_CHANGE_UNSUPPORTED));
        verify(entitlementRepository, never()).save(any());
    }

    @Test
    @DisplayName("更低等级拒绝变更")
    void shouldRejectDowngrade() {
        EntitlementVO existing = existing(3L, LocalDateTime.now().plusDays(10));
        when(entitlementRepository.detail(ACCOUNT_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(existing);
        stubLevels(Map.of(3L, level(3L, 3), 1L, level(1L, 1)));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> entitlementDomain.activate(req(1L, 720)));

        assertTrue(exception.equalsCode(EntitlementErrorCode.ENTITLEMENT_LEVEL_CHANGE_UNSUPPORTED));
        verify(entitlementRepository, never()).save(any());
    }

    @Test
    @DisplayName("已到期后重新激活")
    void shouldReactivateExpired() {
        EntitlementVO existing = existing(1L, LocalDateTime.now().minusDays(1));
        when(entitlementRepository.detail(ACCOUNT_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(existing);
        stubLevels(Map.of(1L, level(1L, 1)));
        when(entitlementRepository.save(any())).thenReturn(1L);

        entitlementDomain.activate(req(1L, 720));

        ArgumentCaptor<EntitlementVO> captor = ArgumentCaptor.forClass(EntitlementVO.class);
        verify(entitlementRepository).save(captor.capture());
        EntitlementVO saved = captor.getValue();
        assertEquals(1L, saved.getId());
        assertEquals(saved.getStartTime().plusHours(720), saved.getEndTime());
        assertTrue(saved.getStartTime().isAfter(LocalDateTime.now().minusMinutes(1)));
    }

    @Test
    @DisplayName("等级端或场景不匹配拒绝")
    void shouldRejectLevelMismatch() {
        stubLevels(Map.of(1L, level(1L, 1, AccountEnum.Client.CHANNEL,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> entitlementDomain.activate(req(1L, 720)));

        assertTrue(exception.equalsCode(EntitlementErrorCode.ENTITLEMENT_LEVEL_MISMATCH));
    }

    @Test
    @DisplayName("等级未启用拒绝")
    void shouldRejectDisabledLevel() {
        LevelVO disabled = level(1L, 1);
        disabled.setEnable(CommonEnum.YesOrNo.NO);
        stubLevels(Map.of(1L, disabled));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> entitlementDomain.activate(req(1L, 720)));

        assertTrue(exception.equalsCode(EntitlementErrorCode.ENTITLEMENT_LEVEL_DISABLED));
    }

    @Test
    @DisplayName("有效期不大于0拒绝")
    void shouldRejectInvalidValidity() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> entitlementDomain.activate(req(1L, 0)));

        assertTrue(exception.equalsCode(EntitlementErrorCode.ENTITLEMENT_VALIDITY_INVALID));
    }

    @Test
    @DisplayName("权益名称不能为空")
    void shouldRejectBlankEntitlementName() {
        EntitlementActivateReq req = req(1L, 720);
        req.setEntitlementName(" ");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> entitlementDomain.activate(req));

        assertTrue(exception.equalsCode(EntitlementErrorCode.ENTITLEMENT_INVALID));
    }

    @Test
    @DisplayName("同等级续费覆盖权益名称快照")
    void shouldOverwriteEntitlementNameOnRenewal() {
        EntitlementVO existing = existing(2L, LocalDateTime.now().plusDays(10));
        when(entitlementRepository.detail(ACCOUNT_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE)).thenReturn(existing);
        stubLevels(Map.of(2L, level(2L, 2)));
        when(entitlementRepository.save(any())).thenReturn(1L);
        EntitlementActivateReq req = req(2L, 720);
        req.setEntitlementName("续费套餐");

        entitlementDomain.activate(req);

        ArgumentCaptor<EntitlementVO> captor = ArgumentCaptor.forClass(EntitlementVO.class);
        verify(entitlementRepository).save(captor.capture());
        assertEquals("续费套餐", captor.getValue().getEntitlementName());
    }

    @Test
    @DisplayName("当前权益已过期时返回空")
    void shouldReturnNullForExpiredCurrent() {
        when(entitlementRepository.detail(ACCOUNT_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE))
                .thenReturn(existing(1L, LocalDateTime.now().minusMinutes(1)));

        assertNull(entitlementDomain.current(ACCOUNT_ID, AccountEnum.Client.SUPPLIER,
                PrivilegeEnum.PlanType.ENTERPRISE_SERVICE));
    }

    @Test
    @DisplayName("当前权益列表过滤已过期")
    void shouldFilterExpiredCurrentList() {
        EntitlementVO active = existing(1L, LocalDateTime.now().plusDays(1));
        EntitlementVO expired = existing(2L, LocalDateTime.now().minusMinutes(1));
        expired.setPlanType(PrivilegeEnum.PlanType.VIP);
        when(entitlementRepository.list(ACCOUNT_ID, AccountEnum.Client.SUPPLIER))
                .thenReturn(List.of(active, expired));

        List<EntitlementVO> entitlements = entitlementDomain.currentList(ACCOUNT_ID, AccountEnum.Client.SUPPLIER);

        assertEquals(1, entitlements.size());
        assertSame(active, entitlements.get(0));
    }

    @Test
    @DisplayName("过期任务委托仓储批量刷新")
    void shouldExpireByRepository() {
        when(entitlementRepository.expire(any())).thenReturn(3);

        assertEquals(3, entitlementDomain.expire());
    }

    @Test
    @DisplayName("激活按账号+端+场景加分布式锁")
    void shouldLockActivationByAccountClientPlan() throws NoSuchMethodException {
        Method activate = AccountEntitlementDomainImpl.class.getMethod("activate", EntitlementActivateReq.class);
        DistributedLock lock = activate.getAnnotation(DistributedLock.class);

        assertNotNull(lock, "activate 必须声明 @DistributedLock");
        assertEquals("'entitlement:' + #req.accountId + ':' + #req.client + ':' + #req.planType", lock.key());
    }

    private EntitlementActivateReq req(Long levelId, Integer validityHours) {
        EntitlementActivateReq req = new EntitlementActivateReq();
        req.setAccountId(ACCOUNT_ID);
        req.setClient(AccountEnum.Client.SUPPLIER);
        req.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
        req.setEntitlementName("企业服务年包");
        req.setLevelId(levelId);
        req.setPackageId(200L);
        req.setValidityHours(validityHours);
        req.setOrderNo("PAY001");
        return req;
    }

    private LevelVO level(Long id, Integer value) {
        return level(id, value, AccountEnum.Client.SUPPLIER, PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
    }

    private LevelVO level(Long id, Integer value, AccountEnum.Client client, PrivilegeEnum.PlanType planType) {
        LevelVO level = new LevelVO();
        level.setId(id);
        level.setType(client);
        level.setPlanType(planType);
        level.setValue(value);
        level.setEnable(CommonEnum.YesOrNo.YES);
        return level;
    }

    private EntitlementVO existing(Long levelId, LocalDateTime endTime) {
        EntitlementVO entitlement = new EntitlementVO();
        entitlement.setId(1L);
        entitlement.setAccountId(ACCOUNT_ID);
        entitlement.setClient(AccountEnum.Client.SUPPLIER);
        entitlement.setPlanType(PrivilegeEnum.PlanType.ENTERPRISE_SERVICE);
        entitlement.setEntitlementName("企业服务年包");
        entitlement.setLevelId(levelId);
        entitlement.setPackageId(200L);
        entitlement.setStartTime(LocalDateTime.now().minusDays(30));
        entitlement.setEndTime(endTime);
        entitlement.setState(EntitlementEnum.State.ACTIVE);
        return entitlement;
    }

    private void stubLevels(Map<Long, LevelVO> levels) {
        when(levelRepository.list(any())).thenAnswer(invocation -> {
            LevelQuery query = invocation.getArgument(0);
            LevelVO level = levels.get(query.getId());
            return level == null ? List.of() : List.of(level);
        });
    }
}
