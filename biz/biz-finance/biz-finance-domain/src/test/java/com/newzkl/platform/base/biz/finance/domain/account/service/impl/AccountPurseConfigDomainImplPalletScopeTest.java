package com.newzkl.platform.base.biz.finance.domain.account.service.impl;

import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseConfigRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.ConfigChannelRepository;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigChannelVO;
import com.newzkl.platform.base.biz.finance.model.account.vo.ServiceFeeConfigVO;
import com.newzkl.platform.base.common.ddd.facade.AmountRateDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 渠道商选品范围(palletScope)写读链测试 (96 选品范围修复 P0-3)
 *
 * <p>背景: 原写链在领域层丢弃 {@code palletScope}, 读链不回填, 前端只能靠自身兜底显示,
 * 配置"接口 200、库不变"。本测试锁定三条口径: ①保存透传并持久化; ②保存后回显等于入参;
 * ③缺省口径统一为 {@code ALL_PLATFORM}(1)。</p>
 *
 * @author KC
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("渠道商选品范围写读链-96 P0-3")
class AccountPurseConfigDomainImplPalletScopeTest {

    /**
     * 渠道商账号ID
     */
    private static final Long CHANNEL_ID = 5001L;

    /**
     * 阶梯金额(分)
     */
    private static final Integer STEP_AMOUNT = 10000;

    /**
     * 阶梯费率
     */
    private static final Double STEP_RATE = 0.05;

    @Mock
    private AccountPurseConfigRepository accountPurseConfigRepository;

    @Mock
    private ConfigChannelRepository configChannelRepository;

    @InjectMocks
    private AccountPurseConfigDomainImpl accountPurseConfigDomain;

    /**
     * 构造服务费配置入参
     *
     * @param palletScope 选品范围
     * @return 服务费配置VO
     */
    private ServiceFeeConfigVO serviceFeeConfig(ChannelEnum.PalletScope palletScope) {
        AmountRateDTO item = new AmountRateDTO();
        item.setAmount(STEP_AMOUNT);
        item.setRate(STEP_RATE);
        ServiceFeeConfigVO vo = new ServiceFeeConfigVO();
        vo.setItemList(List.of(item));
        vo.setPalletScope(palletScope);
        return vo;
    }

    @Test
    @DisplayName("保存: palletScope 透传到仓储层(原实现被丢弃)")
    void serviceFeeConfigEdit_shouldPropagatePalletScope() {
        accountPurseConfigDomain.serviceFeeConfigEdit(
                CHANNEL_ID, serviceFeeConfig(ChannelEnum.PalletScope.BIND_MARKET));

        ArgumentCaptor<ConfigChannelVO> captor = ArgumentCaptor.forClass(ConfigChannelVO.class);
        verify(configChannelRepository).saveChannelConfig(captor.capture());
        ConfigChannelVO saved = captor.getValue();
        assertEquals(CHANNEL_ID, saved.getChannelId());
        assertEquals(ChannelEnum.PalletScope.BIND_MARKET, saved.getPalletScope(), "选品范围必须透传落库");
        assertNotNull(saved.getPlatformConfig(), "阶梯配置仍按原逻辑写入");
        assertEquals(STEP_RATE, saved.getPlatformNowValue());
    }

    @Test
    @DisplayName("保存后回显: 回读值等于入参(端到端一致)")
    void saveThenQuery_shouldEchoSavedPalletScope() {
        accountPurseConfigDomain.serviceFeeConfigEdit(
                CHANNEL_ID, serviceFeeConfig(ChannelEnum.PalletScope.BIND_MARKET));

        ArgumentCaptor<ConfigChannelVO> captor = ArgumentCaptor.forClass(ConfigChannelVO.class);
        verify(configChannelRepository).saveChannelConfig(captor.capture());
        when(configChannelRepository.queryChannelConfig(any())).thenReturn(captor.getValue());

        ServiceFeeConfigVO echo = accountPurseConfigDomain.queryServiceFeeConfig(CHANNEL_ID);

        assertEquals(ChannelEnum.PalletScope.BIND_MARKET, echo.getPalletScope());
        assertEquals(1, echo.getItemList().size(), "阶梯配置回显不受影响");
    }

    @Test
    @DisplayName("回显: 库内为全平台时如实回显 1, 不回退成 2")
    void queryShouldEchoAllPlatformTruth() {
        ConfigChannelVO stored = new ConfigChannelVO();
        stored.setChannelId(CHANNEL_ID);
        stored.setPlatformConfig("{\"10000\":0.05}");
        stored.setPlatformNowValue(STEP_RATE);
        stored.setPalletScope(ChannelEnum.PalletScope.ALL_PLATFORM);
        when(configChannelRepository.queryChannelConfig(CHANNEL_ID)).thenReturn(stored);

        ServiceFeeConfigVO echo = accountPurseConfigDomain.queryServiceFeeConfig(CHANNEL_ID);

        assertEquals(ChannelEnum.PalletScope.ALL_PLATFORM, echo.getPalletScope());
    }

    @Test
    @DisplayName("回显: 无配置行时兜底全平台(1), 与 DDL 默认一致")
    void queryWithoutConfig_shouldFallbackAllPlatform() {
        when(configChannelRepository.queryChannelConfig(CHANNEL_ID)).thenReturn(null);

        ServiceFeeConfigVO echo = accountPurseConfigDomain.queryServiceFeeConfig(CHANNEL_ID);

        assertEquals(ChannelEnum.PalletScope.ALL_PLATFORM, echo.getPalletScope());
        assertEquals(0, echo.getItemList().size());
    }

    @Test
    @DisplayName("回显: 库内列历史为空时兜底全平台(1)")
    void queryWithNullColumn_shouldFallbackAllPlatform() {
        ConfigChannelVO stored = new ConfigChannelVO();
        stored.setChannelId(CHANNEL_ID);
        stored.setPlatformConfig("{}");
        stored.setPalletScope(null);
        when(configChannelRepository.queryChannelConfig(CHANNEL_ID)).thenReturn(stored);

        ServiceFeeConfigVO echo = accountPurseConfigDomain.queryServiceFeeConfig(CHANNEL_ID);

        assertEquals(ChannelEnum.PalletScope.ALL_PLATFORM, echo.getPalletScope());
    }

    @Test
    @DisplayName("保存: 入参未带 palletScope 时原样传 null(不覆盖库内已有值)")
    void serviceFeeConfigEdit_shouldKeepNullPalletScope() {
        accountPurseConfigDomain.serviceFeeConfigEdit(CHANNEL_ID, serviceFeeConfig(null));

        ArgumentCaptor<ConfigChannelVO> captor = ArgumentCaptor.forClass(ConfigChannelVO.class);
        verify(configChannelRepository).saveChannelConfig(captor.capture());
        assertNull(captor.getValue().getPalletScope(), "空值表示不改动, 由仓储层按空值不覆盖落库");
    }
}
