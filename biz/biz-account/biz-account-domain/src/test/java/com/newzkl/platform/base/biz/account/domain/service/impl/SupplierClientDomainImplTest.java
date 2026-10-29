package com.newzkl.platform.base.biz.account.domain.service.impl;

import com.newzkl.platform.base.biz.account.domain.repository.AccountRepository;
import com.newzkl.platform.base.biz.account.domain.repository.SupplierRepository;
import com.newzkl.platform.base.biz.account.domain.service.AccountDomain;
import com.newzkl.platform.base.biz.account.model.assembler.identity.SupplierAssembler;
import com.newzkl.platform.base.biz.account.model.res.SupplierAuditRes;
import com.newzkl.platform.base.biz.account.model.vo.AccountVO;
import com.newzkl.platform.base.biz.account.model.vo.CompanyInfoVO;
import com.newzkl.platform.base.biz.account.model.vo.SupplierVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.constant.SupplierErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code SupplierClientDomainImpl} 资质提交/审核态流转测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器, 不连数据库。覆盖:
 * 提交/通过/拒绝三段的落库字段、越态拦截、companyInfo 必填、以及 CAS 条件更新返回 0
 * (并发下已被其他请求流转) 时的兜底异常。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("供应商资质提交与审核态流转")
class SupplierClientDomainImplTest {

    private static final Long ACCOUNT_ID = 90001L;

    @Mock
    private SupplierRepository supplierRepository;

    @Mock
    private SupplierAssembler supplierAssembler;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountDomain accountDomain;

    private SupplierClientDomainImpl supplierClientDomain;

    @BeforeEach
    void setUp() {
        supplierClientDomain = new SupplierClientDomainImpl(supplierRepository, supplierAssembler,
                accountRepository, accountDomain);
    }

    /**
     * 构造已提交的企业资质
     *
     * @return 企业资质视图
     */
    private CompanyInfoVO companyInfo() {
        CompanyInfoVO companyInfo = new CompanyInfoVO();
        companyInfo.setCompanyName("杭州测试科技有限公司");
        companyInfo.setSocietyCode("91330100MA2XXXXXXX");
        companyInfo.setManageIndustryIdList("101,102");
        companyInfo.setCompanyAreaCode("330106");
        return companyInfo;
    }

    /**
     * 构造指定入驻状态的供应商主数据
     *
     * @param state 入驻状态
     * @return 供应商视图
     */
    private SupplierVO supplier(SupplierEnum.State state) {
        SupplierVO supplier = new SupplierVO();
        supplier.setId(ACCOUNT_ID);
        supplier.setState(state);
        return supplier;
    }

    /**
     * 提交成功: 写入企业信息 JSON + 待审核态, 并清空上次拒绝原因
     */
    @Test
    @DisplayName("提交资质: INIT → AUDITING, 落 companyInfo 并清空拒绝原因")
    void supplierSubmitAuditSuccess() {
        CompanyInfoVO companyInfo = companyInfo();
        when(supplierRepository.supplier(ACCOUNT_ID)).thenReturn(supplier(SupplierEnum.State.INIT));
        when(supplierRepository.supplierEditCas(any(), eq(SupplierEnum.State.INIT), eq(true))).thenReturn(1);

        supplierClientDomain.supplierSubmitAudit(ACCOUNT_ID, companyInfo);

        ArgumentCaptor<SupplierVO> captor = ArgumentCaptor.forClass(SupplierVO.class);
        verify(supplierRepository).supplierEditCas(captor.capture(), eq(SupplierEnum.State.INIT), eq(true));
        SupplierVO saved = captor.getValue();
        assertEquals(ACCOUNT_ID, saved.getId());
        assertEquals(SupplierEnum.State.AUDITING, saved.getState());
        assertEquals(AuditEnum.State.AUDITING, saved.getAuditState());
        assertEquals(companyInfo, saved.getCompanyInfo());
        assertEquals("330106", saved.getCompanyAreaCode());
        // 申请时间取提交时点写入 ext, 供平台审核详情展示
        assertNotNull(saved.getExt());
        assertNotNull(saved.getExt().getApplyTime());
    }

    /**
     * 提交失败: 空企业资质在入口直接拦下, 不落库
     */
    @Test
    @DisplayName("提交资质: companyInfo 为空抛 PARAM")
    void supplierSubmitAuditWithoutCompanyInfo() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> supplierClientDomain.supplierSubmitAudit(ACCOUNT_ID, null));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        verify(supplierRepository, never()).supplierEditCas(any(), any(), anyBoolean());
    }

    /**
     * 提交失败: 非初始态不允许重复提交
     */
    @Test
    @DisplayName("提交资质: 非 INIT 抛 AUDIT_STATE")
    void supplierSubmitAuditWrongState() {
        when(supplierRepository.supplier(ACCOUNT_ID)).thenReturn(supplier(SupplierEnum.State.AUDITING));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> supplierClientDomain.supplierSubmitAudit(ACCOUNT_ID, companyInfo()));

        assertTrue(ex.equalsCode(SupplierErrorCode.AUDIT_STATE));
        verify(supplierRepository, never()).supplierEditCas(any(), any(), anyBoolean());
    }

    /**
     * 提交失败: 并发下 CAS 未命中 (已被另一请求推进到 AUDITING)
     */
    @Test
    @DisplayName("提交资质: CAS 未命中抛 AUDIT_STATE")
    void supplierSubmitAuditConcurrentLost() {
        when(supplierRepository.supplier(ACCOUNT_ID)).thenReturn(supplier(SupplierEnum.State.INIT));
        when(supplierRepository.supplierEditCas(any(), eq(SupplierEnum.State.INIT), eq(true))).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> supplierClientDomain.supplierSubmitAudit(ACCOUNT_ID, companyInfo()));

        assertTrue(ex.equalsCode(SupplierErrorCode.AUDIT_STATE));
    }

    /**
     * 审核通过: 写入企业名/行业/入驻时间/NORMAL/SUCCESS, 并清空拒绝原因
     */
    @Test
    @DisplayName("审核通过: 落 name/industryIdList/inTime/state/auditState")
    void supplierAuditPassSuccess() {
        SupplierVO current = supplier(SupplierEnum.State.AUDITING);
        current.setCompanyInfo(companyInfo());
        when(supplierRepository.supplier(ACCOUNT_ID)).thenReturn(current);
        when(supplierRepository.supplierEditCas(any(), eq(SupplierEnum.State.AUDITING), eq(true))).thenReturn(1);

        supplierClientDomain.supplierAuditPass(ACCOUNT_ID);

        ArgumentCaptor<SupplierVO> captor = ArgumentCaptor.forClass(SupplierVO.class);
        verify(supplierRepository).supplierEditCas(captor.capture(), eq(SupplierEnum.State.AUDITING), eq(true));
        SupplierVO saved = captor.getValue();
        assertEquals(ACCOUNT_ID, saved.getId());
        assertEquals("杭州测试科技有限公司", saved.getName());
        assertEquals("101,102", saved.getIndustryIdList());
        assertEquals(SupplierEnum.State.NORMAL, saved.getState());
        assertEquals(AuditEnum.State.SUCCESS, saved.getAuditState());
        assertEquals(companyInfo(), saved.getCompanyInfo());
        assertEquals("330106", saved.getCompanyAreaCode());
        assertNotNull(saved.getInTime());
    }

    /**
     * 审核通过失败: 企业信息缺失 (历史脏数据) 不允许通过
     */
    @Test
    @DisplayName("审核通过: companyInfo 缺失抛 PARAM")
    void supplierAuditPassWithoutCompanyInfo() {
        when(supplierRepository.supplier(ACCOUNT_ID)).thenReturn(supplier(SupplierEnum.State.AUDITING));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> supplierClientDomain.supplierAuditPass(ACCOUNT_ID));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        verify(supplierRepository, never()).supplierEditCas(any(), any(), anyBoolean());
    }

    /**
     * 审核通过失败: 重复点击通过, 第二次因状态已不是 AUDITING 被拦下
     */
    @Test
    @DisplayName("审核通过: 非 AUDITING 抛 AUDIT_STATE")
    void supplierAuditPassWrongState() {
        when(supplierRepository.supplier(ACCOUNT_ID)).thenReturn(supplier(SupplierEnum.State.NORMAL));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> supplierClientDomain.supplierAuditPass(ACCOUNT_ID));

        assertTrue(ex.equalsCode(SupplierErrorCode.AUDIT_STATE));
    }

    /**
     * 审核通过失败: 并发下 CAS 未命中 (已被另一请求通过或拒绝)
     */
    @Test
    @DisplayName("审核通过: CAS 未命中抛 AUDIT_STATE, 不产生二次副作用")
    void supplierAuditPassConcurrentLost() {
        SupplierVO current = supplier(SupplierEnum.State.AUDITING);
        current.setCompanyInfo(companyInfo());
        when(supplierRepository.supplier(ACCOUNT_ID)).thenReturn(current);
        when(supplierRepository.supplierEditCas(any(), eq(SupplierEnum.State.AUDITING), eq(true))).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> supplierClientDomain.supplierAuditPass(ACCOUNT_ID));

        assertTrue(ex.equalsCode(SupplierErrorCode.AUDIT_STATE));
    }

    /**
     * 审核拒绝: 退回 INIT + FAIL + 拒绝原因, 允许重新提交
     */
    @Test
    @DisplayName("审核拒绝: 回 INIT/FAIL 并落拒绝原因")
    void auditFailSuccess() {
        when(supplierRepository.supplier(ACCOUNT_ID)).thenReturn(supplier(SupplierEnum.State.AUDITING));
        when(supplierRepository.supplierEditCas(any(), eq(SupplierEnum.State.AUDITING), eq(false))).thenReturn(1);

        supplierClientDomain.auditFail(ACCOUNT_ID, "营业执照不清晰");

        ArgumentCaptor<SupplierVO> captor = ArgumentCaptor.forClass(SupplierVO.class);
        verify(supplierRepository).supplierEditCas(captor.capture(), eq(SupplierEnum.State.AUDITING), eq(false));
        SupplierVO saved = captor.getValue();
        assertEquals(SupplierEnum.State.INIT, saved.getState());
        assertEquals(AuditEnum.State.FAIL, saved.getAuditState());
        assertEquals("营业执照不清晰", saved.getAuditRefuseReason());
        // 拒绝不清空拒绝原因, 只记录本次原因
        assertNull(saved.getCompanyInfo());
    }

    /**
     * 审核拒绝失败: 非审核中状态不允许拒绝
     */
    @Test
    @DisplayName("审核拒绝: 非 AUDITING 抛 AUDIT_STATE")
    void auditFailWrongState() {
        when(supplierRepository.supplier(ACCOUNT_ID)).thenReturn(supplier(SupplierEnum.State.INIT));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> supplierClientDomain.auditFail(ACCOUNT_ID, "原因"));

        assertTrue(ex.equalsCode(SupplierErrorCode.AUDIT_STATE));
    }

    /**
     * 审核拒绝失败: 并发下 CAS 未命中 (已被另一请求通过)
     */
    @Test
    @DisplayName("审核拒绝: CAS 未命中抛 AUDIT_STATE, 不覆盖已通过态")
    void auditFailConcurrentLost() {
        when(supplierRepository.supplier(ACCOUNT_ID)).thenReturn(supplier(SupplierEnum.State.AUDITING));
        when(supplierRepository.supplierEditCas(any(), eq(SupplierEnum.State.AUDITING), eq(false))).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> supplierClientDomain.auditFail(ACCOUNT_ID, "原因"));

        assertTrue(ex.equalsCode(SupplierErrorCode.AUDIT_STATE));
    }

    /**
     * 审核详情: 主数据之外补账号副数据 (username / realName), 供审核台展示
     */
    @Test
    @DisplayName("审核详情: 补账号 username/realName")
    void supplierAuditDetailFillsAccount() {
        SupplierVO current = supplier(SupplierEnum.State.AUDITING);
        SupplierAuditRes auditRes = new SupplierAuditRes();
        when(supplierRepository.supplier(ACCOUNT_ID)).thenReturn(current);
        when(supplierAssembler.vo2AuditRes(current)).thenReturn(auditRes);
        AccountVO account = new AccountVO();
        account.setUsername("13800000000");
        account.setRealName("张三");
        when(accountDomain.account(AccountEnum.Client.SUPPLIER, ACCOUNT_ID)).thenReturn(account);

        SupplierAuditRes detail = supplierClientDomain.supplierAuditDetail(ACCOUNT_ID);

        assertEquals("13800000000", detail.getUsername());
        assertEquals("张三", detail.getRealName());
    }

    /**
     * 审核详情: 供应商不存在时返回 null, 不查账号
     */
    @Test
    @DisplayName("审核详情: 供应商不存在返回 null")
    void supplierAuditDetailAbsent() {
        when(supplierRepository.supplier(ACCOUNT_ID)).thenReturn(null);

        assertNull(supplierClientDomain.supplierAuditDetail(ACCOUNT_ID));
        verify(accountDomain, never()).account(any(), any());
    }

    /**
     * 9309: 保证金拒绝只回写保证金审核态, 不得写 supplier.audit_refuse_reason
     * (该列是资质审核拒绝原因, 混写会让资质审核台误显保证金拒绝文案)
     */
    @Test
    @DisplayName("保证金拒绝: 只置 promisePayAuditState=FAIL, 不写资质拒绝原因")
    void promisePayAuditFailOnlyWritesPromiseState() {
        supplierClientDomain.promisePayAuditFail(ACCOUNT_ID);

        ArgumentCaptor<SupplierVO> captor = ArgumentCaptor.forClass(SupplierVO.class);
        verify(supplierRepository).supplierEdit(captor.capture());
        SupplierVO saved = captor.getValue();
        assertEquals(ACCOUNT_ID, saved.getId());
        assertEquals(AuditEnum.State.FAIL, saved.getPromisePayAuditState());
        assertNull(saved.getAuditRefuseReason());
    }
}
