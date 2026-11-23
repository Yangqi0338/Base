package com.newzkl.platform.base.biz.market.domain.market.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.api.PrivilegeLevelApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.RedemptionCodeBatchRepository;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.RedemptionCodeRepository;
import com.newzkl.platform.base.biz.market.domain.market.VirtualPackageDomain;
import com.newzkl.platform.base.biz.market.domain.market.support.RedemptionCodeGenerator;
import com.newzkl.platform.base.biz.market.model.dto.market.PrivilegeLevelDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.RedemptionCodeBatchDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.RedemptionCodeDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.RedemptionCodeRedeemDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.VirtualPackageDTO;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeBatchQuery;
import com.newzkl.platform.base.biz.market.model.query.market.RedemptionCodeQuery;
import com.newzkl.platform.base.biz.market.model.req.market.RedemptionCodeBatchCreateReq;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeBatchRes;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeExportRes;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.RedemptionCodeErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 兑换码领域服务测试
 *
 * <p>覆盖批次创建校验、券码生成、状态流转、核销规则与统计</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("兑换码领域服务")
class RedemptionCodeDomainImplTest {

    private static final Long ACCOUNT_ID = 300L;

    private static final String PHONE = "13800000000";

    @Mock
    private RedemptionCodeBatchRepository batchRepository;

    @Mock
    private RedemptionCodeRepository codeRepository;

    @Mock
    private VirtualPackageDomain virtualPackageDomain;

    @Mock
    private PrivilegeLevelApi privilegeLevelApi;

    @Spy
    private RedemptionCodeGenerator codeGenerator = new RedemptionCodeGenerator();

    @InjectMocks
    private RedemptionCodeDomainImpl redemptionCodeDomain;

    @Test
    @DisplayName("创建批次保存活动配置并生成券码")
    @SuppressWarnings("unchecked")
    void shouldCreateBatchAndGenerateCodes() {
        when(virtualPackageDomain.get(10L)).thenReturn(servicePackage());
        when(batchRepository.create(any())).thenReturn(100L);
        when(codeRepository.listExistingCodes(any())).thenReturn(Set.of());
        RedemptionCodeBatchCreateReq req = createReq();
        req.setQuantity(3);
        req.setAssociationWord("客户A兑换码");

        redemptionCodeDomain.create(req);

        ArgumentCaptor<RedemptionCodeBatchDTO> batchCaptor = ArgumentCaptor.forClass(RedemptionCodeBatchDTO.class);
        verify(batchRepository).create(batchCaptor.capture());
        assertEquals(RedemptionCodeEnum.BatchState.ACTIVE, batchCaptor.getValue().getState());
        assertEquals(List.of(AccountEnum.Identity.SUPPLIER), batchCaptor.getValue().getApplicableIdentities());
        assertEquals("客户A兑换码", batchCaptor.getValue().getAssociationWord());

        ArgumentCaptor<List<RedemptionCodeDTO>> codesCaptor = ArgumentCaptor.forClass(List.class);
        verify(codeRepository).createCodes(codesCaptor.capture());
        List<RedemptionCodeDTO> codes = codesCaptor.getValue();
        assertEquals(3, codes.size());
        codes.forEach(code -> {
            assertEquals(100L, code.getBatchId());
            assertEquals(RedemptionCodeEnum.CodeState.UNUSED, code.getState());
            assertTrue(code.getCode().matches("[A-HJKMNP-Z2-9]{16}"));
        });
    }

    @Test
    @DisplayName("关联非服务套餐拒绝创建")
    void shouldRejectNonServicePackage() {
        VirtualPackageDTO seat = servicePackage();
        seat.setPackageType(PackageEnum.Type.SEAT);
        when(virtualPackageDomain.get(10L)).thenReturn(seat);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.create(createReq()));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.RELATION_PACKAGE_INVALID));
        verify(batchRepository, never()).create(any());
    }

    @Test
    @DisplayName("适用对象超出套餐可售范围拒绝创建")
    void shouldRejectApplicableOutOfSaleScope() {
        when(virtualPackageDomain.get(10L)).thenReturn(servicePackage());
        RedemptionCodeBatchCreateReq req = createReq();
        req.setApplicableIdentities(List.of(AccountEnum.Identity.CHANNEL));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.create(req));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.APPLICABLE_SCOPE_INVALID));
        verify(batchRepository, never()).create(any());
    }

    @Test
    @DisplayName("兑换开始时间不早于截止时间拒绝创建")
    void shouldRejectInvalidTimeWindow() {
        when(virtualPackageDomain.get(10L)).thenReturn(servicePackage());
        RedemptionCodeBatchCreateReq req = createReq();
        req.setEndTime(req.getStartTime());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.create(req));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.VALIDITY_TIME_INVALID));
    }

    @Test
    @DisplayName("关联类型为空拒绝创建")
    void shouldRejectUnsupportedRelationType() {
        RedemptionCodeBatchCreateReq req = createReq();
        req.setRelationType(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.create(req));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.RELATION_TYPE_UNSUPPORTED));
    }

    @Test
    @DisplayName("批次分页返回已使用与已过期数量")
    void shouldFillBatchCounts() {
        Page<RedemptionCodeBatchDTO> page = new Page<>(1, 10);
        page.setRecords(List.of(batch()));
        page.setTotal(1);
        when(batchRepository.page(any())).thenReturn(page);
        when(codeRepository.countByBatchIdsAndState(any(), eq(RedemptionCodeEnum.CodeState.USED)))
                .thenReturn(Map.of(100L, 20L));
        when(codeRepository.countByBatchIdsAndState(any(), eq(RedemptionCodeEnum.CodeState.EXPIRED)))
                .thenReturn(Map.of(100L, 5L));

        Page<RedemptionCodeBatchRes> result = redemptionCodeDomain.page(new RedemptionCodeBatchQuery());

        assertEquals(1, result.getRecords().size());
        assertEquals(20L, result.getRecords().get(0).getUsedCount());
        assertEquals(5L, result.getRecords().get(0).getExpiredCount());
    }

    @Test
    @DisplayName("提前结束批次把未使用券码置为已过期")
    void shouldEndBatchAndExpireUnusedCodes() {
        when(batchRepository.detail(100L)).thenReturn(batch());
        when(batchRepository.updateState(100L, RedemptionCodeEnum.BatchState.ACTIVE,
                RedemptionCodeEnum.BatchState.ENDED)).thenReturn(1);

        redemptionCodeDomain.end(100L);

        verify(batchRepository).updateState(100L, RedemptionCodeEnum.BatchState.ACTIVE,
                RedemptionCodeEnum.BatchState.ENDED);
        verify(codeRepository).updateStateByBatch(100L, RedemptionCodeEnum.CodeState.EXPIRED);
    }

    @Test
    @DisplayName("已结束批次重复结束不更新")
    void shouldIgnoreEndOfEndedBatch() {
        RedemptionCodeBatchDTO ended = batch();
        ended.setState(RedemptionCodeEnum.BatchState.ENDED);
        when(batchRepository.detail(100L)).thenReturn(ended);

        redemptionCodeDomain.end(100L);

        verify(batchRepository, never()).updateState(any(), any(), any());
    }

    @Test
    @DisplayName("作废批次把未使用券码置为已作废")
    void shouldCancelBatchAndCancelUnusedCodes() {
        when(batchRepository.detail(100L)).thenReturn(batch());
        when(batchRepository.updateState(100L, RedemptionCodeEnum.BatchState.ACTIVE,
                RedemptionCodeEnum.BatchState.CANCELLED)).thenReturn(1);

        redemptionCodeDomain.cancel(100L);

        verify(batchRepository).updateState(100L, RedemptionCodeEnum.BatchState.ACTIVE,
                RedemptionCodeEnum.BatchState.CANCELLED);
        verify(codeRepository).updateStateByBatch(100L, RedemptionCodeEnum.CodeState.CANCELLED);
    }

    @Test
    @DisplayName("已作废批次不能提前结束")
    void shouldRejectEndOfCancelledBatch() {
        RedemptionCodeBatchDTO cancelled = batch();
        cancelled.setState(RedemptionCodeEnum.BatchState.CANCELLED);
        when(batchRepository.detail(100L)).thenReturn(cancelled);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.end(100L));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.BATCH_STATE_INVALID));
    }

    @Test
    @DisplayName("券码不存在拒绝核销")
    void shouldRejectMissingCode() {
        when(codeRepository.detailByCode(anyString())).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.CODE_NOT_FOUND));
    }

    @Test
    @DisplayName("输入转为大写并去除首尾空格")
    void shouldNormalizeCodeInput() {
        when(codeRepository.detailByCode("ABCDEFGHJKMNPQRS")).thenReturn(null);

        assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.redeem(" abcdefghjkmnpqrs ", ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        verify(codeRepository).detailByCode("ABCDEFGHJKMNPQRS");
    }

    @Test
    @DisplayName("其他账号提交已使用券码拒绝")
    void shouldRejectUsedCodeOfOtherAccount() {
        RedemptionCodeDTO used = code(RedemptionCodeEnum.CodeState.USED);
        used.setUsedAccountId(999L);
        when(codeRepository.detailByCode(anyString())).thenReturn(used);
        when(batchRepository.detail(100L)).thenReturn(batch());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.redeem(used.getCode(), ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.CODE_USED));
    }

    @Test
    @DisplayName("同账号重复提交已使用券码返回成功且不重复加权益")
    void shouldReturnSuccessForRepeatedSameAccount() {
        RedemptionCodeDTO used = code(RedemptionCodeEnum.CodeState.USED);
        used.setUsedAccountId(ACCOUNT_ID);
        when(codeRepository.detailByCode(anyString())).thenReturn(used);
        when(batchRepository.detail(100L)).thenReturn(batch());
        when(virtualPackageDomain.get(10L)).thenReturn(servicePackage());
        when(privilegeLevelApi.level(1L)).thenReturn(level());

        RedemptionCodeRedeemDTO res = redemptionCodeDomain.redeem(used.getCode(), ACCOUNT_ID, PHONE,
                AccountEnum.Identity.SUPPLIER);

        assertEquals(used.getCode(), res.getCode());
        assertFalse(res.isActivate());
    }

    @Test
    @DisplayName("已过期券码拒绝核销")
    void shouldRejectExpiredCode() {
        RedemptionCodeDTO expired = code(RedemptionCodeEnum.CodeState.EXPIRED);
        when(codeRepository.detailByCode(anyString())).thenReturn(expired);
        when(batchRepository.detail(100L)).thenReturn(batch());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.redeem(expired.getCode(), ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.CODE_EXPIRED));
    }

    @Test
    @DisplayName("已作废券码拒绝核销")
    void shouldRejectCancelledCode() {
        RedemptionCodeDTO cancelled = code(RedemptionCodeEnum.CodeState.CANCELLED);
        when(codeRepository.detailByCode(anyString())).thenReturn(cancelled);
        when(batchRepository.detail(100L)).thenReturn(batch());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.redeem(cancelled.getCode(), ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.CODE_CANCELLED));
    }

    @Test
    @DisplayName("批次非活动状态拒绝核销")
    void shouldRejectInactiveBatch() {
        when(codeRepository.detailByCode(anyString())).thenReturn(code(RedemptionCodeEnum.CodeState.UNUSED));
        RedemptionCodeBatchDTO ended = batch();
        ended.setState(RedemptionCodeEnum.BatchState.ENDED);
        when(batchRepository.detail(100L)).thenReturn(ended);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.BATCH_NOT_ACTIVE));
    }

    @Test
    @DisplayName("早于开始时间拒绝核销")
    void shouldRejectBeforeStartTime() {
        when(codeRepository.detailByCode(anyString())).thenReturn(code(RedemptionCodeEnum.CodeState.UNUSED));
        RedemptionCodeBatchDTO batch = batch();
        batch.setStartTime(LocalDateTime.now().plusDays(1));
        batch.setEndTime(LocalDateTime.now().plusDays(2));
        when(batchRepository.detail(100L)).thenReturn(batch);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.BATCH_NOT_ACTIVE));
    }

    @Test
    @DisplayName("晚于截止时间拒绝核销")
    void shouldRejectAfterEndTime() {
        when(codeRepository.detailByCode(anyString())).thenReturn(code(RedemptionCodeEnum.CodeState.UNUSED));
        RedemptionCodeBatchDTO batch = batch();
        batch.setStartTime(LocalDateTime.now().minusDays(2));
        batch.setEndTime(LocalDateTime.now().minusDays(1));
        when(batchRepository.detail(100L)).thenReturn(batch);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.BATCH_NOT_ACTIVE));
    }

    @Test
    @DisplayName("身份不在适用对象内拒绝核销")
    void shouldRejectIdentityNotApplicable() {
        when(codeRepository.detailByCode(anyString())).thenReturn(code(RedemptionCodeEnum.CodeState.UNUSED));
        when(batchRepository.detail(100L)).thenReturn(batch());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.CHANNEL));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.IDENTITY_NOT_APPLICABLE));
        verify(virtualPackageDomain, never()).get(any());
    }

    @Test
    @DisplayName("套餐不可售拒绝核销")
    void shouldRejectPackageNotSale() {
        when(codeRepository.detailByCode(anyString())).thenReturn(code(RedemptionCodeEnum.CodeState.UNUSED));
        when(batchRepository.detail(100L)).thenReturn(batch());
        VirtualPackageDTO disabled = servicePackage();
        disabled.setState(CommonEnum.YesOrNo.NO);
        when(virtualPackageDomain.get(10L)).thenReturn(disabled);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        assertTrue(exception.equalsCode(PackageErrorCode.PACKAGE_NOT_SALE));
    }

    @Test
    @DisplayName("达到单账号使用限制拒绝核销")
    void shouldRejectWhenAccountLimitReached() {
        RedemptionCodeBatchDTO batch = batch();
        batch.setPerAccountLimit(1);
        when(codeRepository.detailByCode(anyString())).thenReturn(code(RedemptionCodeEnum.CodeState.UNUSED));
        when(batchRepository.detail(100L)).thenReturn(batch);
        when(virtualPackageDomain.get(10L)).thenReturn(servicePackage());
        when(codeRepository.countUsedByBatchAndAccount(100L, ACCOUNT_ID)).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.redeem("ABCDEFGHJKMNPQRS", ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.ACCOUNT_LIMIT_EXCEEDED));
        verify(codeRepository, never()).use(any(), any(), any(), any());
    }

    @Test
    @DisplayName("首次核销写入账号手机号并返回待激活权益")
    void shouldRedeemAndMarkActivationRequired() {
        RedemptionCodeDTO code = code(RedemptionCodeEnum.CodeState.UNUSED);
        when(codeRepository.detailByCode(anyString())).thenReturn(code);
        when(batchRepository.detail(100L)).thenReturn(batch());
        when(virtualPackageDomain.get(10L)).thenReturn(servicePackage());
        when(codeRepository.use(eq(1000L), eq(ACCOUNT_ID), eq(PHONE), any())).thenReturn(1);
        when(privilegeLevelApi.level(1L)).thenReturn(level());

        RedemptionCodeRedeemDTO result = redemptionCodeDomain.redeem(code.getCode(), ACCOUNT_ID, PHONE,
                AccountEnum.Identity.SUPPLIER);

        assertTrue(result.isActivate());
        assertEquals(ACCOUNT_ID, result.getAccountId());
        assertEquals(AccountEnum.Client.SUPPLIER, result.getClient());
        assertEquals(1L, result.getLevelId());
        assertEquals(10L, result.getPackageId());
        assertEquals(8760, result.getValidityHours());
        assertEquals("企业服务一级", result.getLevelName());
    }

    @Test
    @DisplayName("状态CAS失败且同账号已使用返回成功")
    void shouldReturnSuccessWhenCasLostToSameAccount() {
        RedemptionCodeDTO code = code(RedemptionCodeEnum.CodeState.UNUSED);
        when(codeRepository.detailByCode(anyString())).thenReturn(code);
        when(batchRepository.detail(100L)).thenReturn(batch());
        when(virtualPackageDomain.get(10L)).thenReturn(servicePackage());
        when(codeRepository.use(eq(1000L), eq(ACCOUNT_ID), eq(PHONE), any())).thenReturn(0);
        RedemptionCodeDTO used = code(RedemptionCodeEnum.CodeState.USED);
        used.setUsedAccountId(ACCOUNT_ID);
        when(codeRepository.detail(1000L)).thenReturn(used);
        when(privilegeLevelApi.level(1L)).thenReturn(level());

        RedemptionCodeRedeemDTO res = redemptionCodeDomain.redeem(code.getCode(), ACCOUNT_ID, PHONE,
                AccountEnum.Identity.SUPPLIER);

        assertEquals(used.getCode(), res.getCode());
        assertFalse(res.isActivate());
    }

    @Test
    @DisplayName("状态CAS失败且其他账号已使用拒绝")
    void shouldRejectWhenCasLostToOtherAccount() {
        RedemptionCodeDTO code = code(RedemptionCodeEnum.CodeState.UNUSED);
        when(codeRepository.detailByCode(anyString())).thenReturn(code);
        when(batchRepository.detail(100L)).thenReturn(batch());
        when(virtualPackageDomain.get(10L)).thenReturn(servicePackage());
        when(codeRepository.use(eq(1000L), eq(ACCOUNT_ID), eq(PHONE), any())).thenReturn(0);
        RedemptionCodeDTO used = code(RedemptionCodeEnum.CodeState.USED);
        used.setUsedAccountId(999L);
        when(codeRepository.detail(1000L)).thenReturn(used);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> redemptionCodeDomain.redeem(code.getCode(), ACCOUNT_ID, PHONE,
                        AccountEnum.Identity.SUPPLIER));

        assertTrue(exception.equalsCode(RedemptionCodeErrorCode.CODE_USED));
    }

    @Test
    @DisplayName("导出默认返回未使用券码")
    void shouldExportUnusedCodesByDefault() {
        when(batchRepository.detail(100L)).thenReturn(batch());
        when(virtualPackageDomain.get(10L)).thenReturn(servicePackage());
        RedemptionCodeDTO code = code(RedemptionCodeEnum.CodeState.UNUSED);
        when(codeRepository.list(any())).thenReturn(List.of(code));

        List<RedemptionCodeExportRes> result = redemptionCodeDomain.export(100L, null);

        assertEquals(1, result.size());
        assertEquals(code.getCode(), result.get(0).getCode());
        assertEquals("活动一", result.get(0).getActivityName());
        assertEquals("企业服务年包", result.get(0).getPackageName());
        ArgumentCaptor<RedemptionCodeQuery> captor = ArgumentCaptor.forClass(RedemptionCodeQuery.class);
        verify(codeRepository).list(captor.capture());
        assertEquals(RedemptionCodeEnum.CodeState.UNUSED, captor.getValue().getState());
    }

    @Test
    @DisplayName("到期任务关闭批次并置券码过期")
    void shouldExpireEndedBatches() {
        when(batchRepository.listActiveEndedBefore(any())).thenReturn(List.of(batch()));
        when(batchRepository.updateState(100L, RedemptionCodeEnum.BatchState.ACTIVE,
                RedemptionCodeEnum.BatchState.ENDED)).thenReturn(1);

        int count = redemptionCodeDomain.expire();

        assertEquals(1, count);
        verify(batchRepository).updateState(100L, RedemptionCodeEnum.BatchState.ACTIVE,
                RedemptionCodeEnum.BatchState.ENDED);
        verify(codeRepository).updateStateByBatch(100L, RedemptionCodeEnum.CodeState.EXPIRED);
    }

    private RedemptionCodeBatchCreateReq createReq() {
        RedemptionCodeBatchCreateReq req = new RedemptionCodeBatchCreateReq();
        req.setActivityName("活动一");
        req.setActivityShortName("活动");
        req.setRelationType(RedemptionCodeEnum.RelationType.ENTERPRISE_SERVICE);
        req.setRelationId(10L);
        req.setApplicableIdentities(List.of(AccountEnum.Identity.SUPPLIER, AccountEnum.Identity.SUPPLIER));
        req.setStartTime(LocalDateTime.now().minusDays(1));
        req.setEndTime(LocalDateTime.now().plusDays(1));
        req.setQuantity(3);
        return req;
    }

    private RedemptionCodeBatchDTO batch() {
        RedemptionCodeBatchDTO batch = new RedemptionCodeBatchDTO();
        batch.setId(100L);
        batch.setActivityName("活动一");
        batch.setRelationType(RedemptionCodeEnum.RelationType.ENTERPRISE_SERVICE);
        batch.setRelationId(10L);
        batch.setApplicableIdentities(List.of(AccountEnum.Identity.SUPPLIER));
        batch.setStartTime(LocalDateTime.now().minusDays(1));
        batch.setEndTime(LocalDateTime.now().plusDays(1));
        batch.setQuantity(100);
        batch.setState(RedemptionCodeEnum.BatchState.ACTIVE);
        return batch;
    }

    private RedemptionCodeDTO code(RedemptionCodeEnum.CodeState state) {
        RedemptionCodeDTO code = new RedemptionCodeDTO();
        code.setId(1000L);
        code.setBatchId(100L);
        code.setCode("ABCDEFGHJKMNPQRS");
        code.setState(state);
        return code;
    }

    private VirtualPackageDTO servicePackage() {
        VirtualPackageDTO packageDTO = new VirtualPackageDTO();
        packageDTO.setId(10L);
        packageDTO.setPackageName("企业服务年包");
        packageDTO.setPackageType(PackageEnum.Type.SERVICE);
        packageDTO.setLevelId(1L);
        packageDTO.setSaleScope(List.of(AccountEnum.Identity.SUPPLIER));
        packageDTO.setState(CommonEnum.YesOrNo.YES);
        packageDTO.setBaseValidityHours(8760);
        return packageDTO;
    }

    private PrivilegeLevelDTO level() {
        PrivilegeLevelDTO level = new PrivilegeLevelDTO();
        level.setId(1L);
        level.setName("企业服务一级");
        return level;
    }
}
