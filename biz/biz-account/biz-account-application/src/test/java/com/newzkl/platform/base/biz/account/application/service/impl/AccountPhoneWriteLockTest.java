package com.newzkl.platform.base.biz.account.application.service.impl;

import com.newzkl.platform.base.biz.account.domain.adapt.api.PermissionApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.ChannelRepository;
import com.newzkl.platform.base.biz.account.domain.repository.EmpRepository;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.domain.repository.SupplierRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.model.assembler.AccountAssembler;
import com.newzkl.platform.base.biz.account.model.req.AccountQuery;
import com.newzkl.platform.base.biz.account.model.req.AdminRegisterIdentityReq;
import com.newzkl.platform.base.biz.account.model.req.SubAccountSaveReq;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 账号手机号写入口安全测试
 *
 * <p>覆盖: 注册/子账号手机号写入口的分布式锁声明, 以及改绑手机号时的端内唯一校验。
 * 纯 JUnit 5 + Mockito, 不启动 Spring 容器。
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("账号手机号写入口: 锁 + 唯一校验")
class AccountPhoneWriteLockTest {

    private static final Long MAIN_ID = 1001L;
    private static final Long SUB_ID = 2002L;

    @Mock
    private AccountDomain accountDomain;
    @Mock
    private AccountRepository accountRepository;
    @Mock
    private AccountAssembler accountAssembler;
    @Mock
    private PermissionApi permissionApi;
    @Mock
    private MemberRepository memberRepository;
    @Mock
    private EmpRepository empRepository;
    @Mock
    private SupplierRepository supplierRepository;
    @Mock
    private ChannelRepository channelRepository;
    @Mock
    private StoreApi storeApi;

    @InjectMocks
    private AccountServiceImpl accountService;

    @Test
    @DisplayName("管理员建号与子账号保存均声明手机号维度的分布式锁")
    void phoneWriteMethodsShouldDeclareLock() throws NoSuchMethodException {
        assertPhoneLocked(AccountServiceImpl.class.getMethod("identityCreate", AdminRegisterIdentityReq.class));
        assertPhoneLocked(AccountServiceImpl.class.getMethod("subSave", SubAccountSaveReq.class));
    }

    @Test
    @DisplayName("改绑手机号被同端其他账号占用时拒绝, 且不落库")
    void subSaveShouldRejectPhoneOccupiedByAnotherAccount() {
        AccountVO sub = subAccount("13800000001");
        when(accountDomain.account(AccountEnum.Client.ADMIN, SUB_ID)).thenReturn(sub);
        AccountVO other = new AccountVO();
        other.setId(3003L);
        other.setPhone("13900000002");
        when(accountRepository.accountList(any(AccountQuery.class))).thenReturn(List.of(other));

        SubAccountSaveReq req = new SubAccountSaveReq();
        req.setId(SUB_ID);
        req.setPhone("13900000002");
        req.setNickname("改绑");

        BusinessException exception;
        try (MockedStatic<SecurityUtils> securityMock = mockStatic(SecurityUtils.class)) {
            securityMock.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);
            securityMock.when(SecurityUtils::getAccountId).thenReturn(MAIN_ID);

            exception = assertThrows(BusinessException.class, () -> accountService.subSave(req));
        }

        assertTrue(exception.equalsCode(AccountErrorCode.EXIST_USERNAME));
        verify(accountRepository, never()).accountEdit(any(), any());
    }

    @Test
    @DisplayName("手机号未变更时不触发占用校验, 正常保存")
    void subSaveShouldSkipCheckWhenPhoneUnchanged() {
        AccountVO sub = subAccount("13800000001");
        when(accountDomain.account(AccountEnum.Client.ADMIN, SUB_ID)).thenReturn(sub);
        when(accountRepository.accountEdit(any(), any())).thenReturn(true);

        SubAccountSaveReq req = new SubAccountSaveReq();
        req.setId(SUB_ID);
        req.setPhone("13800000001");
        req.setNickname("仅改昵称");

        try (MockedStatic<SecurityUtils> securityMock = mockStatic(SecurityUtils.class)) {
            securityMock.when(SecurityUtils::getClient).thenReturn(AccountEnum.Client.ADMIN);
            securityMock.when(SecurityUtils::getAccountId).thenReturn(MAIN_ID);

            assertDoesNotThrow(() -> accountService.subSave(req));
        }

        verify(accountRepository, never()).accountList(any());
        verify(accountRepository).accountEdit(any(), any());
    }

    /**
     * 断言方法声明了手机号维度的分布式锁
     *
     * @param method 目标方法
     */
    private void assertPhoneLocked(Method method) {
        DistributedLock lock = method.getAnnotation(DistributedLock.class);
        assertNotNull(lock, method.getName() + " 必须声明 @DistributedLock");
        assertTrue(lock.key().startsWith("'account:phone:'"),
                method.getName() + " 锁 key 必须以 account:phone: 开头, 实际: " + lock.key());
    }

    /**
     * 构造子账号视图
     *
     * @param phone 手机号
     * @return 子账号
     */
    private AccountVO subAccount(String phone) {
        AccountVO sub = new AccountVO();
        sub.setId(SUB_ID);
        sub.setClient(AccountEnum.Client.ADMIN);
        sub.setPhone(phone);
        sub.setMainAccountId(MAIN_ID);
        return sub;
    }
}

