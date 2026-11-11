package com.newzkl.platform.base.biz.finance.domain.account.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseConfigRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.ConfigChannelRepository;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 供应商配置算力比例测试
 *
 * <p>锁定三条口径: ①保存供应商配置时比例必须是 1~1000000 的正整数;
 * ②充值比例只从供应商配置读取, 未配置时拒绝充值; ③算力换算按分值 × 比例取整数</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("供应商配置算力比例")
class AccountPurseConfigDomainImplSupplierConfigTest {

    @Mock
    private AccountPurseConfigRepository accountPurseConfigRepository;

    @Mock
    private ConfigChannelRepository configChannelRepository;

    @InjectMocks
    private AccountPurseConfigDomainImpl accountPurseConfigDomain;

    /**
     * 构造供应商配置入参
     *
     * @param ratio 兑换比例
     * @return 供应商配置
     */
    private ConfigSupplierVO config(Integer ratio) {
        ConfigSupplierVO config = new ConfigSupplierVO();
        config.setRatio(ratio);
        return config;
    }

    @Test
    @DisplayName("保存: 合法比例与供应商字段整体写入")
    void saveSupplierConfig_shouldPropagateValidRatioAndFields() {
        ConfigSupplierVO config = config(100);
        config.setDepositSettleSub(5);

        accountPurseConfigDomain.saveSupplierConfig(config);

        verify(accountPurseConfigRepository).saveSupplierConfig(config);
    }

    @Test
    @DisplayName("保存: 比例为 null 拒绝")
    void saveSupplierConfig_shouldRejectNullRatio() {
        assertThrows(BusinessException.class, () -> accountPurseConfigDomain.saveSupplierConfig(config(null)));
        verify(accountPurseConfigRepository, never()).saveSupplierConfig(any());
    }

    @Test
    @DisplayName("保存: 比例 0 与负数拒绝")
    void saveSupplierConfig_shouldRejectNonPositiveRatio() {
        assertThrows(BusinessException.class, () -> accountPurseConfigDomain.saveSupplierConfig(config(0)));
        assertThrows(BusinessException.class, () -> accountPurseConfigDomain.saveSupplierConfig(config(-1)));
        verify(accountPurseConfigRepository, never()).saveSupplierConfig(any());
    }

    @Test
    @DisplayName("保存: 比例超上限拒绝")
    void saveSupplierConfig_shouldRejectRatioAboveMax() {
        assertThrows(BusinessException.class, () -> accountPurseConfigDomain.saveSupplierConfig(config(1_000_001)));
        verify(accountPurseConfigRepository, never()).saveSupplierConfig(any());
    }

    @Test
    @DisplayName("读取: 未配置时拒绝充值, 不使用默认比例")
    void requireRatio_shouldRejectWhenNotConfigured() {
        when(accountPurseConfigRepository.querySupplierConfig()).thenReturn(new ConfigSupplierVO());

        assertThrows(BusinessException.class, () -> accountPurseConfigDomain.requireRatio());
    }

    @Test
    @DisplayName("读取: 返回供应商配置中的比例")
    void requireRatio_shouldReturnConfiguredRatio() {
        when(accountPurseConfigRepository.querySupplierConfig()).thenReturn(config(100));

        assertEquals(100, accountPurseConfigDomain.requireRatio());
    }

    @Test
    @DisplayName("换算: 充值金额分值 × 比例, 恒为整数不取整")
    void convertToComputing_shouldMultiplyCentByRatio() {
        when(accountPurseConfigRepository.querySupplierConfig()).thenReturn(config(1));
        assertEquals(1000L, accountPurseConfigDomain.convertToComputing(Money.of(1000L)));

        when(accountPurseConfigRepository.querySupplierConfig()).thenReturn(config(7));
        assertEquals(7000L, accountPurseConfigDomain.convertToComputing(Money.of(1000L)));
    }

    @Test
    @DisplayName("换算: 比例未配置时拒绝")
    void convertToComputing_shouldRejectWhenRatioMissing() {
        when(accountPurseConfigRepository.querySupplierConfig()).thenReturn(new ConfigSupplierVO());

        assertThrows(BusinessException.class, () -> accountPurseConfigDomain.convertToComputing(Money.of(1000L)));
    }

    @Test
    @DisplayName("换算: 乘积溢出 long 时显式失败")
    void convertToComputing_shouldRejectOverflow() {
        when(accountPurseConfigRepository.querySupplierConfig()).thenReturn(config(2));

        assertThrows(ArithmeticException.class,
                () -> accountPurseConfigDomain.convertToComputing(Money.of(Long.MAX_VALUE)));
    }
}
