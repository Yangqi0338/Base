package com.newzkl.platform.base.biz.sys.action.controller;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.sys.domain.service.DictDomain;
import com.newzkl.platform.base.biz.sys.model.dict.req.DictReq;
import com.newzkl.platform.base.biz.sys.model.dict.res.DictRes;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.FissionConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 平台裂变配置控制器测试
 *
 * <p>字典 {@code FISSION_CONFIG} (1016) 存储 7 个固定角色的显示名称、提现/团队/转赠开关
 * 与账号名称; 未配置时返回原型默认值, 保存整体覆盖并与一期配置隔离</p>
 *
 * @author noah
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("平台裂变配置")
class FissionConfigControllerTest {

    private static final long FISSION_CONFIG_CODE = DictEnum.Key.FISSION_CONFIG.getCode();

    @Mock
    private DictDomain dictDomain;

    @InjectMocks
    private ConfigController configController;

    @Test
    @DisplayName("fissionConfigGet: 字典未配置返回原型默认配置")
    void fissionConfigGetWithoutDictShouldReturnDefaultConfig() {
        when(dictDomain.dictVOByCode(FISSION_CONFIG_CODE)).thenReturn(null);

        FissionConfigVO config = configController.fissionConfigGet().getData();

        assertNotNull(config);
        assertEquals(7, config.getRoles().size());
        assertEquals(0, config.getRoles().get(0).getRole());
        assertEquals("报单者", config.getRoles().get(0).getDisplayName());
        assertEquals(3, config.getRoles().get(3).getRole());
        assertEquals("三级", config.getRoles().get(3).getDisplayName());
        assertEquals("间接店主", config.getRoles().get(6).getDisplayName());
        assertTrue(config.getWithdrawSettings().getBalanceWithdraw());
        assertFalse(config.getWithdrawSettings().getCciWithdraw());
        assertFalse(config.getWithdrawSettings().getCciCoinWithdraw());
        assertTrue(config.getTeamSettings().getShowDirect());
        assertFalse(config.getTeamSettings().getShowIndirect());
        assertTrue(config.getTransferSettings().getBalanceTransfer());
        assertFalse(config.getTransferSettings().getCciTransfer());
        assertEquals("金豆", config.getAccountNames().getCommissionName());
        assertEquals("CCI", config.getAccountNames().getCciName());
    }

    @Test
    @DisplayName("fissionConfigGet: 字典值为空返回默认配置")
    void fissionConfigGetWithEmptyValueShouldReturnDefaultConfig() {
        DictRes dictRes = new DictRes();
        dictRes.setValue("");
        when(dictDomain.dictVOByCode(FISSION_CONFIG_CODE)).thenReturn(dictRes);

        FissionConfigVO config = configController.fissionConfigGet().getData();

        assertEquals(7, config.getRoles().size());
        assertEquals("报单者", config.getRoles().get(0).getDisplayName());
    }

    @Test
    @DisplayName("fissionConfigGet: 已配置返回字典值")
    void fissionConfigGetShouldParseConfiguredValues() {
        DictRes dictRes = new DictRes();
        dictRes.setValue("{\"roles\":[{\"role\":0,\"displayName\":\"合伙人\"}],"
                + "\"withdrawSettings\":{\"balanceWithdraw\":false,\"cciWithdraw\":true,\"cciCoinWithdraw\":true},"
                + "\"teamSettings\":{\"showDirect\":false,\"showIndirect\":true},"
                + "\"transferSettings\":{\"balanceTransfer\":false,\"cciTransfer\":true},"
                + "\"accountNames\":{\"commissionName\":\"佣金\",\"cciName\":\"CCI币\"}}");
        when(dictDomain.dictVOByCode(FISSION_CONFIG_CODE)).thenReturn(dictRes);

        FissionConfigVO config = configController.fissionConfigGet().getData();

        assertEquals(1, config.getRoles().size());
        assertEquals("合伙人", config.getRoles().get(0).getDisplayName());
        assertFalse(config.getWithdrawSettings().getBalanceWithdraw());
        assertTrue(config.getWithdrawSettings().getCciWithdraw());
        assertTrue(config.getWithdrawSettings().getCciCoinWithdraw());
        assertFalse(config.getTeamSettings().getShowDirect());
        assertTrue(config.getTeamSettings().getShowIndirect());
        assertFalse(config.getTransferSettings().getBalanceTransfer());
        assertTrue(config.getTransferSettings().getCciTransfer());
        assertEquals("佣金", config.getAccountNames().getCommissionName());
        assertEquals("CCI币", config.getAccountNames().getCciName());
    }

    @Test
    @DisplayName("fissionConfigGet: 字典 JSON 损坏返回默认配置")
    void fissionConfigGetWithBrokenJsonShouldReturnDefaultConfig() {
        DictRes dictRes = new DictRes();
        dictRes.setValue("{invalid-json");
        when(dictDomain.dictVOByCode(FISSION_CONFIG_CODE)).thenReturn(dictRes);

        FissionConfigVO config = configController.fissionConfigGet().getData();

        assertNotNull(config);
        assertEquals(7, config.getRoles().size());
        assertEquals("报单者", config.getRoles().get(0).getDisplayName());
    }

    @Test
    @DisplayName("fissionConfigSet: 整体写入字典 1016")
    void fissionConfigSetShouldSaveToDict() {
        FissionConfigVO config = FissionConfigVO.defaultConfig();
        config.getRoles().get(0).setDisplayName("合伙人");
        config.getWithdrawSettings().setCciWithdraw(true);

        configController.fissionConfigSet(config);

        ArgumentCaptor<DictReq> captor = ArgumentCaptor.forClass(DictReq.class);
        verify(dictDomain).dictSave(captor.capture());
        assertEquals(FISSION_CONFIG_CODE, captor.getValue().getCode());
        JSONObject saved = JSONUtil.parseObj(captor.getValue().getValue());
        assertEquals(7, saved.getJSONArray("roles").size());
        assertEquals("合伙人", saved.getJSONArray("roles").getJSONObject(0).getStr("displayName"));
        assertTrue(saved.getJSONObject("withdrawSettings").getBool("cciWithdraw"));
        assertEquals("金豆", saved.getJSONObject("accountNames").getStr("commissionName"));
    }

    @Test
    @DisplayName("fissionConfigSet→fissionConfigGet 回环一致")
    void fissionConfigSetThenGetShouldRoundTrip() {
        FissionConfigVO config = FissionConfigVO.defaultConfig();
        config.getRoles().get(5).setDisplayName("门店主");
        config.getAccountNames().setCciName("贡献值");

        configController.fissionConfigSet(config);

        ArgumentCaptor<DictReq> captor = ArgumentCaptor.forClass(DictReq.class);
        verify(dictDomain).dictSave(captor.capture());
        DictRes dictRes = new DictRes();
        dictRes.setValue(captor.getValue().getValue());
        when(dictDomain.dictVOByCode(FISSION_CONFIG_CODE)).thenReturn(dictRes);

        FissionConfigVO result = configController.fissionConfigGet().getData();

        assertEquals(7, result.getRoles().size());
        assertEquals("门店主", result.getRoles().get(5).getDisplayName());
        assertEquals("贡献值", result.getAccountNames().getCciName());
    }

    @Test
    @DisplayName("fissionConfigSet: 整体写入包含 CCI币提现开关")
    void fissionConfigSetShouldSaveCciCoinWithdraw() {
        FissionConfigVO config = FissionConfigVO.defaultConfig();
        config.getWithdrawSettings().setCciCoinWithdraw(true);

        configController.fissionConfigSet(config);

        ArgumentCaptor<DictReq> captor = ArgumentCaptor.forClass(DictReq.class);
        verify(dictDomain).dictSave(captor.capture());
        JSONObject saved = JSONUtil.parseObj(captor.getValue().getValue());
        assertTrue(saved.getJSONObject("withdrawSettings").getBool("cciCoinWithdraw"));
    }

    @Test
    @DisplayName("fissionConfigSet: 角色缺失被拒")
    void fissionConfigSetMissingRoleShouldReject() {
        FissionConfigVO config = FissionConfigVO.defaultConfig();
        config.getRoles().remove(6);

        assertThrows(BusinessException.class, () -> configController.fissionConfigSet(config));
        verify(dictDomain, never()).dictSave(any());
    }

    @Test
    @DisplayName("fissionConfigSet: 角色重复被拒")
    void fissionConfigSetDuplicateRoleShouldReject() {
        FissionConfigVO config = FissionConfigVO.defaultConfig();
        config.getRoles().get(1).setRole(0);

        assertThrows(BusinessException.class, () -> configController.fissionConfigSet(config));
        verify(dictDomain, never()).dictSave(any());
    }

    @Test
    @DisplayName("fissionConfigSet: 未知角色编码被拒")
    void fissionConfigSetUnknownRoleShouldReject() {
        FissionConfigVO config = FissionConfigVO.defaultConfig();
        config.getRoles().get(1).setRole(9);

        assertThrows(BusinessException.class, () -> configController.fissionConfigSet(config));
        verify(dictDomain, never()).dictSave(any());
    }

    @Test
    @DisplayName("fissionConfigSet: 角色列表为空被拒")
    void fissionConfigSetNullRolesShouldReject() {
        FissionConfigVO config = FissionConfigVO.defaultConfig();
        config.setRoles(null);

        assertThrows(BusinessException.class, () -> configController.fissionConfigSet(config));
        verify(dictDomain, never()).dictSave(any());
    }

    @Test
    @DisplayName("fissionConfigSet: 名称长度不校验")
    void fissionConfigSetLongNameShouldSave() {
        FissionConfigVO config = FissionConfigVO.defaultConfig();
        config.getRoles().get(0).setDisplayName("12345678901");
        config.getAccountNames().setCciName("12345678901");

        configController.fissionConfigSet(config);

        ArgumentCaptor<DictReq> captor = ArgumentCaptor.forClass(DictReq.class);
        verify(dictDomain).dictSave(captor.capture());
        JSONObject saved = JSONUtil.parseObj(captor.getValue().getValue());
        assertEquals("12345678901", saved.getJSONArray("roles").getJSONObject(0).getStr("displayName"));
        assertEquals("12345678901", saved.getJSONObject("accountNames").getStr("cciName"));
    }

    @Test
    @DisplayName("fissionConfigSet: 空名称允许保存")
    void fissionConfigSetEmptyNameShouldSave() {
        FissionConfigVO config = FissionConfigVO.defaultConfig();
        config.getRoles().get(0).setDisplayName("");
        config.getAccountNames().setCciName("");

        configController.fissionConfigSet(config);

        ArgumentCaptor<DictReq> captor = ArgumentCaptor.forClass(DictReq.class);
        verify(dictDomain).dictSave(captor.capture());
        JSONObject saved = JSONUtil.parseObj(captor.getValue().getValue());
        assertEquals("", saved.getJSONArray("roles").getJSONObject(0).getStr("displayName"));
        assertEquals("", saved.getJSONObject("accountNames").getStr("cciName"));
    }
}
