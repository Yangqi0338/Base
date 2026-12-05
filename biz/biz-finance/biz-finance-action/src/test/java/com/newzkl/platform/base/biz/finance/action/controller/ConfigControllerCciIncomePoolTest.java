package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.model.cci.dto.CciIncomePoolViewDTO;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciIncomePoolRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/**
 * 财务配置控制器 CCI 资金池查询测试
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("CCI 资金池查询接口")
class ConfigControllerCciIncomePoolTest {

    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;
    @Mock
    private CciIncomeDomain cciIncomeDomain;

    @InjectMocks
    private ConfigController configController;

    @Test
    @DisplayName("返回总资金/虚拟资金/单价")
    void cciIncomePoolGet_returnsSnapshot() {
        CciIncomePoolViewDTO view = new CciIncomePoolViewDTO();
        view.setTotalCapital(new BigDecimal("800.00000000"));
        view.setVirtualCapital(new BigDecimal("560.00000000"));
        view.setUnitPrice(new BigDecimal("1.42857143"));
        when(cciIncomeDomain.poolSnapshot()).thenReturn(view);

        PlatformResult<CciIncomePoolRes> result = configController.cciIncomePoolGet();

        CciIncomePoolRes data = result.getData();
        assertEquals(0, data.getTotalCapital().compareTo(new BigDecimal("800.00000000")));
        assertEquals(0, data.getVirtualCapital().compareTo(new BigDecimal("560.00000000")));
        assertEquals(0, data.getUnitPrice().compareTo(new BigDecimal("1.42857143")));
    }
}
