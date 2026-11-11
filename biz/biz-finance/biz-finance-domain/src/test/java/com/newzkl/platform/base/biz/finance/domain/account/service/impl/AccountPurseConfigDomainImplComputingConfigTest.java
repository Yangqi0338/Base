package com.newzkl.platform.base.biz.finance.domain.account.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseConfigRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.ConfigChannelRepository;
import com.newzkl.platform.base.biz.finance.model.purse.vo.ComputingConfigVO;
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
 * 算力账户兑换比例校验与读取测试
 *
 * <p>锁定三条口径: ①比例必须是正整数, 不接受小数 (Integer 类型)、0 或负数;
 * ②未配置时 {@code requireRatio} 拒绝充值, 不内置默认比例; ③合法配置透传落库</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("算力账户兑换比例")
class AccountPurseConfigDomainImplComputingConfigTest {

    @Mock
    private AccountPurseConfigRepository accountPurseConfigRepository;

    @Mock
    private ConfigChannelRepository configChannelRepository;

    @Mock
    private DictApi dictApi;

    @InjectMocks
    private AccountPurseConfigDomainImpl accountPurseConfigDomain;

    /**
     * 构造配置入参
     *
     * @param ratio 兑换比例
     * @return 算力账户配置
     */
    private ComputingConfigVO config(Integer ratio) {
        ComputingConfigVO config = new ComputingConfigVO();
        config.setRatio(ratio);
        return config;
    }

    @Test
    @DisplayName("保存: 合法比例透传到字典端口")
    void saveComputingConfig_shouldPropagateValidRatio() {
        ComputingConfigVO config = config(100);

        accountPurseConfigDomain.saveComputingConfig(config);

        verify(dictApi).saveComputingConfig(config);
    }

    @Test
    @DisplayName("保存: 比例为 null 拒绝")
    void saveComputingConfig_shouldRejectNullRatio() {
        assertThrows(BusinessException.class, () -> accountPurseConfigDomain.saveComputingConfig(config(null)));
        verify(dictApi, never()).saveComputingConfig(any());
    }

    @Test
    @DisplayName("保存: 比例 0 与负数拒绝")
    void saveComputingConfig_shouldRejectNonPositiveRatio() {
        assertThrows(BusinessException.class, () -> accountPurseConfigDomain.saveComputingConfig(config(0)));
        assertThrows(BusinessException.class, () -> accountPurseConfigDomain.saveComputingConfig(config(-1)));
        verify(dictApi, never()).saveComputingConfig(any());
    }

    @Test
    @DisplayName("保存: 比例超上限拒绝")
    void saveComputingConfig_shouldRejectRatioAboveMax() {
        assertThrows(BusinessException.class, () -> accountPurseConfigDomain.saveComputingConfig(config(1_000_001)));
        verify(dictApi, never()).saveComputingConfig(any());
    }

    @Test
    @DisplayName("读取: 未配置时拒绝充值, 不使用默认比例")
    void requireRatio_shouldRejectWhenNotConfigured() {
        when(dictApi.queryComputingConfig()).thenReturn(new ComputingConfigVO());

        assertThrows(BusinessException.class, () -> accountPurseConfigDomain.requireRatio());
    }

    @Test
    @DisplayName("读取: 已配置时返回配置比例")
    void requireRatio_shouldReturnConfiguredRatio() {
        when(dictApi.queryComputingConfig()).thenReturn(config(100));

        assertEquals(100, accountPurseConfigDomain.requireRatio());
    }

    @Test
    @DisplayName("换算: 充值金额分值 × 比例, 恒为整数不取整")
    void convertToComputing_shouldMultiplyCentByRatio() {
        when(dictApi.queryComputingConfig()).thenReturn(config(1));
        assertEquals(1000L, accountPurseConfigDomain.convertToComputing(Money.of(1000L)));

        when(dictApi.queryComputingConfig()).thenReturn(config(7));
        assertEquals(7000L, accountPurseConfigDomain.convertToComputing(Money.of(1000L)));
    }

    @Test
    @DisplayName("换算: 比例未配置时拒绝")
    void convertToComputing_shouldRejectWhenRatioMissing() {
        when(dictApi.queryComputingConfig()).thenReturn(new ComputingConfigVO());

        assertThrows(BusinessException.class, () -> accountPurseConfigDomain.convertToComputing(Money.of(1000L)));
    }

    @Test
    @DisplayName("换算: 乘积溢出 long 时显式失败")
    void convertToComputing_shouldRejectOverflow() {
        when(dictApi.queryComputingConfig()).thenReturn(config(2));

        assertThrows(ArithmeticException.class,
                () -> accountPurseConfigDomain.convertToComputing(Money.of(Long.MAX_VALUE)));
    }
}
