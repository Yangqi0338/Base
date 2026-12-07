package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.sys.facade.IDictFacade;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcQuery;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcReq;
import com.newzkl.platform.base.common.ddd.facade.CciActivityConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import com.newzkl.platform.base.common.ddd.model.properties.AppMarketProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 字典配置读写测试
 *
 * <p>订单配置从字典 {@code ORDER_CONFIG} (1002) 读取充值上下限, <b>字典单位分</b>
 * (100 = 1 元); 供应商配置从字典 {@code SUPPLIER_CONFIG} (1004) 读取供应商字段与算力兑换比例。
 * 字典缺键或值损坏时回退默认值, 不得让 null 流到校验比较处</p>
 *
 * @author KC
 */
@DisplayName("字典配置读写")
class DictApiImplTest {

    private IDictFacade dictFacade;

    private DictApiImpl dictApi;

    @BeforeEach
    void setUp() {
        dictFacade = mock(IDictFacade.class);
        dictApi = new DictApiImpl();
        ReflectionTestUtils.setField(dictApi, "dictFacade", dictFacade);
    }

    @AfterEach
    void resetPhase() {
        AppMarketProperties.configPhase = AppMarketProperties.ConfigPhase.PHASE_1;
    }

    private void stubDict(Long code, String value) {
        when(dictFacade.get(argThat(query -> query != null && Objects.equals(code, query.getCode()))))
                .thenReturn(value);
    }

    @Test
    @DisplayName("已配置上下限: JSON 数字按分读出")
    void queryOrderConfig_shouldParseConfiguredRangeInCent() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(
                "{\"autoReceive\":7,\"notRefund\":15,\"autoAgreeRefund\":3,"
                        + "\"virtualSalesVolumeMin\":0,\"virtualSalesVolumeMax\":10,"
                        + "\"rechargeMinAmount\":5000,\"rechargeMaxAmount\":200000}");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertNotNull(config);
        // 5000 分 = 50 元, 200000 分 = 2000 元
        assertEquals(5000L, config.getRechargeMinAmount().getCent());
        assertEquals(200000L, config.getRechargeMaxAmount().getCent());
        assertEquals(7, config.getAutoReceive());
    }

    @Test
    @DisplayName("兼容旧写入方: 元字符串 (含小数点) 按元解析")
    void queryOrderConfig_shouldParseLegacyYuanString() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(
                "{\"rechargeMinAmount\":\"50.00\",\"rechargeMaxAmount\":\"2000.00\"}");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertEquals(5000L, config.getRechargeMinAmount().getCent());
        assertEquals(200000L, config.getRechargeMaxAmount().getCent());
    }

    @Test
    @DisplayName("纯整数字符串按分解析")
    void queryOrderConfig_shouldParseIntegerStringAsCent() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(
                "{\"rechargeMinAmount\":\"5000\",\"rechargeMaxAmount\":\"200000\"}");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertEquals(5000L, config.getRechargeMinAmount().getCent());
        assertEquals(200000L, config.getRechargeMaxAmount().getCent());
    }

    @Test
    @DisplayName("字典未配置: 回退默认 100 / 10000000 分 (1 / 100000 元)")
    void queryOrderConfig_shouldFallbackDefaultsWhenDictMissing() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(null);

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertNotNull(config);
        assertEquals(100L, config.getRechargeMinAmount().getCent());
        assertEquals(10_000_000L, config.getRechargeMaxAmount().getCent());
    }

    @Test
    @DisplayName("旧字典缺 recharge 键: 回退默认 100 / 10000000 分")
    void queryOrderConfig_shouldFallbackDefaultsWhenFieldsMissing() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(
                "{\"autoReceive\":7,\"notRefund\":15,\"autoAgreeRefund\":3,"
                        + "\"virtualSalesVolumeMin\":0,\"virtualSalesVolumeMax\":10}");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertEquals(100L, config.getRechargeMinAmount().getCent());
        assertEquals(10_000_000L, config.getRechargeMaxAmount().getCent());
        assertEquals(7, config.getAutoReceive());
    }

    @Test
    @DisplayName("字典值损坏: 不抛异常, 回退默认区间")
    void queryOrderConfig_shouldFallbackWhenDictValueBroken() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn("not-a-json");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertNotNull(config);
        assertEquals(100L, config.getRechargeMinAmount().getCent());
        assertEquals(10_000_000L, config.getRechargeMaxAmount().getCent());
    }

    @Test
    @DisplayName("只配一侧: 缺失一侧单独回退默认")
    void queryOrderConfig_shouldFallbackPerSide() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn("{\"rechargeMaxAmount\":5000}");

        OrderConfigVO config = dictApi.queryOrderConfig();

        assertEquals(100L, config.getRechargeMinAmount().getCent());
        assertEquals(5000L, config.getRechargeMaxAmount().getCent());
    }

    @Test
    @DisplayName("阶段一期: 提现/转赠开关读 CCI 配置 1015")
    void currentSwitch_phase1ShouldReadCciConfig() {
        AppMarketProperties.configPhase = AppMarketProperties.ConfigPhase.PHASE_1;
        stubDict(DictEnum.Key.CCI_ACTIVITY_CONFIG.getCode(),
                "{\"withdrawSettings\":{\"balanceWithdraw\":true,\"cciWithdraw\":false},"
                        + "\"transferSettings\":{\"balanceTransfer\":false,\"cciTransfer\":true}}");
        stubDict(DictEnum.Key.FISSION_CONFIG.getCode(),
                "{\"withdrawSettings\":{\"balanceWithdraw\":false,\"cciWithdraw\":true},"
                        + "\"transferSettings\":{\"balanceTransfer\":true,\"cciTransfer\":false}}");

        CciActivityConfigVO.WithdrawSettings withdraw = dictApi.currentWithdrawSettings();
        CciActivityConfigVO.TransferSettings transfer = dictApi.currentTransferSettings();

        assertTrue(withdraw.getBalanceWithdraw());
        assertFalse(withdraw.getCciWithdraw());
        assertFalse(transfer.getBalanceTransfer());
        assertTrue(transfer.getCciTransfer());
    }

    @Test
    @DisplayName("阶段二期: 提现/转赠开关读裂变配置 1016")
    void currentSwitch_phase2ShouldReadFissionConfig() {
        AppMarketProperties.configPhase = AppMarketProperties.ConfigPhase.PHASE_2;
        stubDict(DictEnum.Key.CCI_ACTIVITY_CONFIG.getCode(),
                "{\"withdrawSettings\":{\"balanceWithdraw\":true,\"cciWithdraw\":true},"
                        + "\"transferSettings\":{\"balanceTransfer\":true,\"cciTransfer\":true}}");
        stubDict(DictEnum.Key.FISSION_CONFIG.getCode(),
                "{\"withdrawSettings\":{\"balanceWithdraw\":false,\"cciWithdraw\":true},"
                        + "\"transferSettings\":{\"balanceTransfer\":false,\"cciTransfer\":true}}");

        CciActivityConfigVO.WithdrawSettings withdraw = dictApi.currentWithdrawSettings();
        CciActivityConfigVO.TransferSettings transfer = dictApi.currentTransferSettings();

        assertFalse(withdraw.getBalanceWithdraw());
        assertTrue(withdraw.getCciWithdraw());
        assertFalse(transfer.getBalanceTransfer());
        assertTrue(transfer.getCciTransfer());
    }

    @Test
    @DisplayName("阶段二期: 裂变配置缺失返回空开关, 不回退一期")
    void currentSwitch_phase2MissingShouldReturnEmpty() {
        AppMarketProperties.configPhase = AppMarketProperties.ConfigPhase.PHASE_2;
        stubDict(DictEnum.Key.CCI_ACTIVITY_CONFIG.getCode(),
                "{\"withdrawSettings\":{\"balanceWithdraw\":true,\"cciWithdraw\":true},"
                        + "\"transferSettings\":{\"balanceTransfer\":true,\"cciTransfer\":true}}");
        stubDict(DictEnum.Key.FISSION_CONFIG.getCode(), null);

        CciActivityConfigVO.WithdrawSettings withdraw = dictApi.currentWithdrawSettings();
        CciActivityConfigVO.TransferSettings transfer = dictApi.currentTransferSettings();

        assertNotNull(withdraw);
        assertNull(withdraw.getBalanceWithdraw());
        assertNull(withdraw.getCciWithdraw());
        assertNotNull(transfer);
        assertNull(transfer.getBalanceTransfer());
        assertNull(transfer.getCciTransfer());
    }

    @Test
    @DisplayName("阶段二期: 裂变配置损坏返回空开关, 不抛异常")
    void currentSwitch_phase2BrokenShouldReturnEmpty() {
        AppMarketProperties.configPhase = AppMarketProperties.ConfigPhase.PHASE_2;
        stubDict(DictEnum.Key.FISSION_CONFIG.getCode(), "not-a-json");

        CciActivityConfigVO.WithdrawSettings withdraw = dictApi.currentWithdrawSettings();
        CciActivityConfigVO.TransferSettings transfer = dictApi.currentTransferSettings();

        assertNotNull(withdraw);
        assertNull(withdraw.getBalanceWithdraw());
        assertNotNull(transfer);
        assertNull(transfer.getCciTransfer());
    }

    @Test
    @DisplayName("CCI币提现开关: 二期读 1016 新字段")
    void cciCoinWithdrawEnabled_phase2ShouldReadFissionConfig() {
        AppMarketProperties.configPhase = AppMarketProperties.ConfigPhase.PHASE_2;
        stubDict(DictEnum.Key.FISSION_CONFIG.getCode(),
                "{\"withdrawSettings\":{\"balanceWithdraw\":true,\"cciWithdraw\":false,\"cciCoinWithdraw\":true}}");

        assertTrue(dictApi.cciCoinWithdrawEnabled());
    }

    @Test
    @DisplayName("CCI币提现开关: 二期字段缺省关闭, 与 cciWithdraw 独立")
    void cciCoinWithdrawEnabled_phase2MissingFieldShouldBeFalse() {
        AppMarketProperties.configPhase = AppMarketProperties.ConfigPhase.PHASE_2;
        stubDict(DictEnum.Key.FISSION_CONFIG.getCode(),
                "{\"withdrawSettings\":{\"balanceWithdraw\":true,\"cciWithdraw\":true}}");

        assertFalse(dictApi.cciCoinWithdrawEnabled());
    }

    @Test
    @DisplayName("CCI币提现开关: 二期配置缺失或损坏按未开放")
    void cciCoinWithdrawEnabled_phase2MissingOrBrokenShouldBeFalse() {
        AppMarketProperties.configPhase = AppMarketProperties.ConfigPhase.PHASE_2;
        stubDict(DictEnum.Key.FISSION_CONFIG.getCode(), null);
        assertFalse(dictApi.cciCoinWithdrawEnabled());

        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn("not-a-json");
        assertFalse(dictApi.cciCoinWithdrawEnabled());
    }

    @Test
    @DisplayName("CCI币提现开关: 一期恒 false, 不读任何配置")
    void cciCoinWithdrawEnabled_phase1ShouldAlwaysBeFalse() {
        AppMarketProperties.configPhase = AppMarketProperties.ConfigPhase.PHASE_1;

        assertFalse(dictApi.cciCoinWithdrawEnabled());

        verify(dictFacade, never()).get(any(DictRpcQuery.class));
    }

    @Test
    @DisplayName("供应商配置: 已配置时读出供应商字段与算力比例")
    void querySupplierConfig_shouldParseSupplierFieldsAndRatio() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(
                "{\"depositSettleSub\":5,\"skuSpaceFee\":100,\"purchaseMinimumNum\":2,"
                        + "\"withdrawRate\":6,\"skipPromiseAudit\":1,\"ratio\":100}");

        ConfigSupplierVO config = dictApi.querySupplierConfig();

        assertEquals(5, config.getDepositSettleSub());
        assertEquals(100, config.getSkuSpaceFee());
        assertEquals(2, config.getPurchaseMinimumNum());
        assertEquals(6, config.getWithdrawRate());
        assertEquals(1, config.getSkipPromiseAudit());
        assertEquals(100, config.getRatio());
    }

    @Test
    @DisplayName("供应商配置: 字典未配置时返回默认字段且比例为 null")
    void querySupplierConfig_shouldReturnDefaultsWhenMissing() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn(null);

        ConfigSupplierVO config = dictApi.querySupplierConfig();

        assertEquals(0, config.getSkuSpaceFee());
        assertEquals(0, config.getDepositSettleSub());
        assertEquals(5, config.getWithdrawRate());
        assertEquals(1, config.getPurchaseMinimumNum());
        assertNull(config.getRatio());
    }

    @Test
    @DisplayName("供应商配置: 字典值损坏时返回默认字段且比例为 null, 不抛异常")
    void querySupplierConfig_shouldReturnDefaultsWhenBroken() {
        when(dictFacade.get(any(DictRpcQuery.class))).thenReturn("not-a-json");

        ConfigSupplierVO config = dictApi.querySupplierConfig();

        assertNotNull(config);
        assertEquals(0, config.getSkuSpaceFee());
        assertNull(config.getRatio());
    }

    @Test
    @DisplayName("保存供应商配置: 比例与供应商字段写入同一字典值")
    void saveSupplierConfig_shouldWriteRatioIntoSupplierConfigDict() {
        ConfigSupplierVO config = new ConfigSupplierVO();
        config.setDepositSettleSub(5);
        config.setSkuSpaceFee(100);
        config.setPurchaseMinimumNum(2);
        config.setWithdrawRate(6);
        config.setSkipPromiseAudit(1);
        config.setRatio(100);

        dictApi.saveSupplierConfig(config);

        ArgumentCaptor<DictRpcReq> captor = ArgumentCaptor.forClass(DictRpcReq.class);
        verify(dictFacade).set(captor.capture());
        assertEquals(DictEnum.Key.SUPPLIER_CONFIG.getCode(), captor.getValue().getCode());
        JSONObject saved = JSONUtil.parseObj(captor.getValue().getValue());
        assertEquals(5, saved.getInt("depositSettleSub"));
        assertEquals(100, saved.getInt("skuSpaceFee"));
        assertEquals(2, saved.getInt("purchaseMinimumNum"));
        assertEquals(6, saved.getInt("withdrawRate"));
        assertEquals(1, saved.getInt("skipPromiseAudit"));
        assertEquals(100, saved.getInt("ratio"));
    }
}
