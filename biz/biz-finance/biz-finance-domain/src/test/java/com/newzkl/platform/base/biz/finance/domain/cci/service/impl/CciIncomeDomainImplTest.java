package com.newzkl.platform.base.biz.finance.domain.cci.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.CciIncomePoolRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.CciIncomeRecordRepository;
import com.newzkl.platform.base.biz.finance.model.cci.dto.CciIncomePoolDTO;
import com.newzkl.platform.base.biz.finance.model.cci.dto.CciIncomePoolViewDTO;
import com.newzkl.platform.base.biz.finance.model.cci.dto.CciIncomeRecordDTO;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciIncomeConvertReq;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciIncomeConvertRes;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.CciIncomeConfigVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * CCI 币换算领域测试
 *
 * <p>覆盖换算公式与首笔初始单价、数量向下取整、记录号幂等、资金池加锁顺序、
 * 事务失败不回写池以及 A1/B2 非正与配置缺失的显式失败口径</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CCI 币换算")
class CciIncomeDomainImplTest {

    @Mock
    private CciIncomePoolRepository cciIncomePoolRepository;

    @Mock
    private CciIncomeRecordRepository cciIncomeRecordRepository;

    @Mock
    private DictApi dictApi;

    @InjectMocks
    private CciIncomeDomainImpl cciIncomeDomain;

    private CciIncomeConfigVO config(String d1Yuan, String a1, String b1, String b2) {
        CciIncomeConfigVO config = new CciIncomeConfigVO();
        config.setInitialUnitPrice(d1Yuan == null ? null : Money.of(d1Yuan));
        config.setUserArrivalRatio(a1 == null ? null : new BigDecimal(a1));
        config.setCapitalEntryRatio(b1 == null ? null : new BigDecimal(b1));
        config.setVirtualCapitalEntryRatio(b2 == null ? null : new BigDecimal(b2));
        return config;
    }

    private CciIncomePoolDTO pool(String totalCapital, String virtualCapital) {
        CciIncomePoolDTO pool = new CciIncomePoolDTO();
        pool.setId(1L);
        pool.setTotalCapital(new BigDecimal(totalCapital));
        pool.setVirtualCapital(new BigDecimal(virtualCapital));
        return pool;
    }

    private CciIncomeConvertReq req(String recordNo, String amountYuan) {
        CciIncomeConvertReq req = new CciIncomeConvertReq();
        req.setRecordNo(recordNo);
        req.setAmount(Money.of(amountYuan));
        return req;
    }

    private static void assertDecimal(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected " + expected + " but was " + actual);
    }

    @Test
    @DisplayName("首笔使用初始单价并回写资金池")
    void convert_firstDeposit_shouldUseInitialUnitPrice() {
        when(cciIncomeRecordRepository.getByRecordNo("R1")).thenReturn(null);
        when(cciIncomePoolRepository.getForUpdate()).thenReturn(null, pool("0", "0"));
        when(dictApi.queryCciIncomeConfig()).thenReturn(config("1", "100", "100", "70"));

        CciIncomeConvertRes res = cciIncomeDomain.convert(req("R1", "800.00"));

        assertDecimal("560.00", res.getQuantity());
        assertDecimal("1.42857143", res.getUnitPrice());
        verify(cciIncomePoolRepository).save(any(CciIncomePoolDTO.class));
        ArgumentCaptor<CciIncomePoolDTO> poolCaptor = ArgumentCaptor.forClass(CciIncomePoolDTO.class);
        verify(cciIncomePoolRepository).update(poolCaptor.capture());
        assertDecimal("800", poolCaptor.getValue().getTotalCapital());
        assertDecimal("560", poolCaptor.getValue().getVirtualCapital());
        ArgumentCaptor<CciIncomeRecordDTO> recordCaptor = ArgumentCaptor.forClass(CciIncomeRecordDTO.class);
        verify(cciIncomeRecordRepository).save(recordCaptor.capture());
        assertEquals(80000L, recordCaptor.getValue().getAmount().getCent());
        assertEquals(56000L, recordCaptor.getValue().getQuantity().getCent());
        assertDecimal("1", recordCaptor.getValue().getOldUnitPrice());
        assertDecimal("1.42857143", recordCaptor.getValue().getNewUnitPrice());
    }

    @Test
    @DisplayName("后续入账使用资金池单价而非配置初始单价")
    void convert_subsequentDeposit_shouldUsePoolUnitPrice() {
        when(cciIncomeRecordRepository.getByRecordNo("R2")).thenReturn(null);
        when(cciIncomePoolRepository.getForUpdate()).thenReturn(pool("800", "560"));
        when(dictApi.queryCciIncomeConfig()).thenReturn(config("9.99", "100", "100", "100"));

        CciIncomeConvertRes res = cciIncomeDomain.convert(req("R2", "800.00"));

        assertDecimal("1.42857143", res.getUnitPrice());
        assertDecimal("560.00", res.getQuantity());
        ArgumentCaptor<CciIncomeRecordDTO> recordCaptor = ArgumentCaptor.forClass(CciIncomeRecordDTO.class);
        verify(cciIncomeRecordRepository).save(recordCaptor.capture());
        assertDecimal("1.42857143", recordCaptor.getValue().getOldUnitPrice());
    }

    @Test
    @DisplayName("数量向下取整两位小数")
    void convert_quantity_shouldRoundDown() {
        when(cciIncomeRecordRepository.getByRecordNo("R3")).thenReturn(null);
        when(cciIncomePoolRepository.getForUpdate()).thenReturn(pool("0", "0"));
        when(dictApi.queryCciIncomeConfig()).thenReturn(config("10", "100", "100", "100"));

        CciIncomeConvertRes res = cciIncomeDomain.convert(req("R3", "12.39"));

        assertDecimal("1.23", res.getQuantity());
    }

    @Test
    @DisplayName("重复记录号返回既有结果且不触碰资金池")
    void convert_duplicateRecordNo_shouldReturnExistingWithoutPool() {
        CciIncomeRecordDTO existing = new CciIncomeRecordDTO();
        existing.setRecordNo("R4");
        existing.setQuantity(Money.of("7.50"));
        existing.setNewUnitPrice(new BigDecimal("2.00000000"));
        when(cciIncomeRecordRepository.getByRecordNo("R4")).thenReturn(existing);

        CciIncomeConvertRes res = cciIncomeDomain.convert(req("R4", "10.00"));

        assertDecimal("7.50", res.getQuantity());
        assertDecimal("2", res.getUnitPrice());
        verifyNoInteractions(cciIncomePoolRepository);
    }

    @Test
    @DisplayName("A1 为零: 配置非法显式失败且不落记录")
    void convert_userArrivalRatioZero_shouldThrow() {
        when(cciIncomeRecordRepository.getByRecordNo("R5")).thenReturn(null);
        when(cciIncomePoolRepository.getForUpdate()).thenReturn(pool("0", "0"));
        when(dictApi.queryCciIncomeConfig()).thenReturn(config("1", "0", "100", "70"));

        assertThrows(BusinessException.class, () -> cciIncomeDomain.convert(req("R5", "800.00")));

        verify(cciIncomeRecordRepository, never()).save(any(CciIncomeRecordDTO.class));
        verify(cciIncomePoolRepository, never()).update(any(CciIncomePoolDTO.class));
    }

    @Test
    @DisplayName("B2 为零: 配置非法显式失败且不落记录")
    void convert_virtualCapitalRatioZero_shouldThrow() {
        when(cciIncomeRecordRepository.getByRecordNo("R6")).thenReturn(null);
        when(cciIncomePoolRepository.getForUpdate()).thenReturn(pool("0", "0"));
        when(dictApi.queryCciIncomeConfig()).thenReturn(config("1", "100", "100", "0"));

        assertThrows(BusinessException.class, () -> cciIncomeDomain.convert(req("R6", "800.00")));

        verify(cciIncomeRecordRepository, never()).save(any(CciIncomeRecordDTO.class));
        verify(cciIncomePoolRepository, never()).update(any(CciIncomePoolDTO.class));
    }

    @Test
    @DisplayName("配置缺失: 显式失败且不落记录")
    void convert_configMissing_shouldThrow() {
        when(cciIncomeRecordRepository.getByRecordNo("R7")).thenReturn(null);
        when(cciIncomePoolRepository.getForUpdate()).thenReturn(pool("0", "0"));
        when(dictApi.queryCciIncomeConfig()).thenReturn(new CciIncomeConfigVO());

        assertThrows(BusinessException.class, () -> cciIncomeDomain.convert(req("R7", "800.00")));

        verify(cciIncomeRecordRepository, never()).save(any(CciIncomeRecordDTO.class));
        verify(cciIncomePoolRepository, never()).update(any(CciIncomePoolDTO.class));
    }

    @Test
    @DisplayName("首笔初始单价非正: 显式失败")
    void convert_nonPositiveInitialUnitPrice_shouldThrow() {
        when(cciIncomeRecordRepository.getByRecordNo("R8")).thenReturn(null);
        when(cciIncomePoolRepository.getForUpdate()).thenReturn(pool("0", "0"));
        when(dictApi.queryCciIncomeConfig()).thenReturn(config("0", "100", "100", "70"));

        assertThrows(BusinessException.class, () -> cciIncomeDomain.convert(req("R8", "800.00")));

        verify(cciIncomePoolRepository, never()).update(any(CciIncomePoolDTO.class));
    }

    @Test
    @DisplayName("入参非法: 记录号为空或金额非正直接拒绝")
    void convert_invalidRequest_shouldThrow() {
        assertThrows(BusinessException.class, () -> cciIncomeDomain.convert(req(" ", "1.00")));
        assertThrows(BusinessException.class, () -> cciIncomeDomain.convert(req("R9", "0.00")));
        CciIncomeConvertReq nullAmount = new CciIncomeConvertReq();
        nullAmount.setRecordNo("R9");
        assertThrows(BusinessException.class, () -> cciIncomeDomain.convert(nullAmount));
        verifyNoInteractions(cciIncomeRecordRepository, cciIncomePoolRepository, dictApi);
    }

    @Test
    @DisplayName("锁池后二次查重: 先查记录再锁池再查记录")
    void convert_shouldRecheckRecordAfterLock() {
        when(cciIncomeRecordRepository.getByRecordNo("R10")).thenReturn(null, null);
        when(cciIncomePoolRepository.getForUpdate()).thenReturn(pool("0", "0"));
        when(dictApi.queryCciIncomeConfig()).thenReturn(config("1", "100", "100", "70"));

        cciIncomeDomain.convert(req("R10", "1.00"));

        InOrder inOrder = inOrder(cciIncomeRecordRepository, cciIncomePoolRepository);
        inOrder.verify(cciIncomeRecordRepository).getByRecordNo("R10");
        inOrder.verify(cciIncomePoolRepository).getForUpdate();
        inOrder.verify(cciIncomeRecordRepository).getByRecordNo("R10");
    }

    @Test
    @DisplayName("落记录失败: 不回写资金池")
    void convert_recordSaveFailed_shouldNotUpdatePool() {
        when(cciIncomeRecordRepository.getByRecordNo("R11")).thenReturn(null);
        when(cciIncomePoolRepository.getForUpdate()).thenReturn(pool("0", "0"));
        when(dictApi.queryCciIncomeConfig()).thenReturn(config("1", "100", "100", "70"));
        doThrow(new IllegalStateException("db down"))
                .when(cciIncomeRecordRepository).save(any(CciIncomeRecordDTO.class));

        assertThrows(IllegalStateException.class, () -> cciIncomeDomain.convert(req("R11", "1.00")));

        verify(cciIncomePoolRepository, never()).update(any(CciIncomePoolDTO.class));
    }

    @Test
    @DisplayName("资金池快照: 有池按 S/V 取单价")
    void poolSnapshot_withPool_usesPoolPrice() {
        when(cciIncomePoolRepository.get()).thenReturn(pool("800", "560"));

        CciIncomePoolViewDTO view = cciIncomeDomain.poolSnapshot();

        assertDecimal("800", view.getTotalCapital());
        assertDecimal("560", view.getVirtualCapital());
        assertDecimal("1.42857143", view.getUnitPrice());
        verifyNoInteractions(dictApi);
    }

    @Test
    @DisplayName("资金池快照: 空池取配置初始单价")
    void poolSnapshot_emptyPool_usesInitialPrice() {
        when(cciIncomePoolRepository.get()).thenReturn(pool("0", "0"));
        when(dictApi.queryCciIncomeConfig()).thenReturn(config("9.99", "100", "100", "70"));

        CciIncomePoolViewDTO view = cciIncomeDomain.poolSnapshot();

        assertDecimal("0", view.getTotalCapital());
        assertDecimal("0", view.getVirtualCapital());
        assertDecimal("9.99", view.getUnitPrice());
    }

    @Test
    @DisplayName("资金池快照: 池行缺失按零, 初始单价未配置为空")
    void poolSnapshot_missingPoolAndConfig_returnsZeroAndNullPrice() {
        when(cciIncomePoolRepository.get()).thenReturn(null);
        when(dictApi.queryCciIncomeConfig()).thenReturn(null);

        CciIncomePoolViewDTO view = cciIncomeDomain.poolSnapshot();

        assertDecimal("0", view.getTotalCapital());
        assertDecimal("0", view.getVirtualCapital());
        assertNull(view.getUnitPrice());
    }
}
