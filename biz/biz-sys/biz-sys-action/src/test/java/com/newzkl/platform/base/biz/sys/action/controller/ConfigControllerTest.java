package com.newzkl.platform.base.biz.sys.action.controller;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.newzkl.platform.base.biz.sys.domain.service.DictDomain;
import com.newzkl.platform.base.biz.sys.model.dict.req.DictReq;
import com.newzkl.platform.base.biz.sys.model.dict.res.DictRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.money.MoneyJsonDeserializer;
import com.newzkl.platform.base.common.core.model.money.MoneyJsonSerializer;
import com.newzkl.platform.base.common.ddd.facade.CustomerServiceConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.common.ddd.facade.SupplierLoginInfoVO;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 平台配置控制器测试
 *
 * <p>字典 {@code ORDER_CONFIG} 中充值上下限按<b>分</b>存储。{@code orderGet → orderSet} 回环
 * (中间经 Jackson HTTP 出参/入参) 后必须保持 cent 不变, 不得因 Money 序列化成元而放大 100 倍。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("平台配置")
class ConfigControllerTest {

    private static final long ORDER_CONFIG_CODE = DictEnum.Key.ORDER_CONFIG.getCode();

    private static final long CUSTOMER_SERVICE_CONFIG_CODE = DictEnum.Key.CUSTOMER_SERVICE_CONFIG.getCode();

    private static final long SUPPLIER_LOGIN_INFO_CODE = DictEnum.Key.SUPPLIER_LOGIN_INFO.getCode();

    @Mock
    private DictDomain dictDomain;

    @InjectMocks
    private ConfigController configController;

    /**
     * 模拟 HTTP 出参/入参使用的 Jackson 装配 (Money 元字符串)
     */
    private final ObjectMapper httpMapper = new ObjectMapper().registerModule(new SimpleModule()
            .addSerializer(Money.class, new MoneyJsonSerializer())
            .addDeserializer(Money.class, new MoneyJsonDeserializer()));

    @Test
    @DisplayName("orderGet: 字典分按分还原为 Money")
    void orderGetShouldParseCent() {
        DictRes dictRes = new DictRes();
        dictRes.setValue("{\"autoReceive\":7,\"notRefund\":15,\"autoAgreeRefund\":3,"
                + "\"virtualSalesVolumeMin\":0,\"virtualSalesVolumeMax\":10,"
                + "\"rechargeMinAmount\":100,\"rechargeMaxAmount\":10000000}");
        when(dictDomain.dictVOByCode(ORDER_CONFIG_CODE)).thenReturn(dictRes);

        OrderConfigVO config = configController.orderGet().getData();

        assertNotNull(config);
        assertEquals(100L, config.getRechargeMinAmount().getCent());
        assertEquals(10_000_000L, config.getRechargeMaxAmount().getCent());
        assertEquals(7, config.getAutoReceive());
    }

    @Test
    @DisplayName("orderGet→HTTP Jackson→orderSet 回环: cent 不变 (100/10000000 分)")
    void orderGetToOrderSetRoundTripShouldKeepCent() throws Exception {
        DictRes dictRes = new DictRes();
        dictRes.setValue("{\"autoReceive\":7,\"rechargeMinAmount\":100,\"rechargeMaxAmount\":10000000}");
        when(dictDomain.dictVOByCode(ORDER_CONFIG_CODE)).thenReturn(dictRes);

        // 1. GET: 字典分 → Money(100 分 / 10000000 分)
        OrderConfigVO getResult = configController.orderGet().getData();
        assertEquals(100L, getResult.getRechargeMinAmount().getCent());

        // 2. 模拟 HTTP 出参/入参 (Jackson Money 为元字符串, 如 "1.00" → 反序列化仍为 100 分)
        String httpJson = httpMapper.writeValueAsString(getResult);
        OrderConfigVO setRequest = httpMapper.readValue(httpJson, OrderConfigVO.class);
        assertEquals(100L, setRequest.getRechargeMinAmount().getCent());

        // 3. SET: 写回字典必须仍是分 long
        configController.orderSet(setRequest);

        ArgumentCaptor<DictReq> captor = ArgumentCaptor.forClass(DictReq.class);
        verify(dictDomain).dictSave(captor.capture());
        DictReq saved = captor.getValue();
        assertEquals(ORDER_CONFIG_CODE, saved.getCode());
        JSONObject savedJson = JSONUtil.parseObj(saved.getValue());
        assertEquals(100L, savedJson.getLong("rechargeMinAmount"));
        assertEquals(10_000_000L, savedJson.getLong("rechargeMaxAmount"));
        assertEquals(7, savedJson.getInt("autoReceive"));
    }

    @Test
    @DisplayName("orderSet: 未配置充值上下限时不写该两键, 不产生 0/放大值")
    void orderSetWithoutRechargeAmountShouldOmitKeys() {
        OrderConfigVO config = new OrderConfigVO();
        config.setAutoReceive(7);

        configController.orderSet(config);

        ArgumentCaptor<DictReq> captor = ArgumentCaptor.forClass(DictReq.class);
        verify(dictDomain).dictSave(captor.capture());
        JSONObject savedJson = JSONUtil.parseObj(captor.getValue().getValue());
        assertFalse(savedJson.containsKey("rechargeMinAmount"));
        assertFalse(savedJson.containsKey("rechargeMaxAmount"));
        assertEquals(7, savedJson.getInt("autoReceive"));
    }

    @Test
    @DisplayName("orderGet: 字典为空返回空对象, 不抛异常")
    void orderGetWithEmptyDictShouldReturnEmptyConfig() {
        when(dictDomain.dictVOByCode(ORDER_CONFIG_CODE)).thenReturn(null);

        OrderConfigVO config = configController.orderGet().getData();

        assertNotNull(config);
        // 空对象在读取侧不会回填默认值 (默认值由财务校验入口兜底), 保持 null
        assertEquals(null, config.getRechargeMinAmount());
        assertEquals(null, config.getAutoReceive());
    }

    @Test
    @DisplayName("customerServiceGet: 字典未配置返回全空对象")
    void customerServiceGetWithoutDictShouldReturnEmptyConfig() {
        when(dictDomain.dictVOByCode(CUSTOMER_SERVICE_CONFIG_CODE)).thenReturn(null);

        CustomerServiceConfigVO config = configController.customerServiceGet().getData();

        assertNotNull(config);
        assertNull(config.getQrCodeUrl());
        assertNull(config.getMobilePhone());
        assertNull(config.getLandlinePhone());
        assertNull(config.getDescription());
    }

    @Test
    @DisplayName("customerServiceGet: 字典 JSON 还原各可选字段")
    void customerServiceGetShouldParseFields() {
        DictRes dictRes = new DictRes();
        dictRes.setValue("{\"qrCodeUrl\":\"https://x/qr.png\",\"mobilePhone\":\"18800000000\","
                + "\"landlinePhone\":\"0571-00000001\",\"description\":\"工作日9:00-18:00\"}");
        when(dictDomain.dictVOByCode(CUSTOMER_SERVICE_CONFIG_CODE)).thenReturn(dictRes);

        CustomerServiceConfigVO config = configController.customerServiceGet().getData();

        assertEquals("https://x/qr.png", config.getQrCodeUrl());
        assertEquals("18800000000", config.getMobilePhone());
        assertEquals("0571-00000001", config.getLandlinePhone());
        assertEquals("工作日9:00-18:00", config.getDescription());
    }

    @Test
    @DisplayName("customerServiceSet: 各字段写入字典")
    void customerServiceSetShouldSaveFields() {
        CustomerServiceConfigVO config = new CustomerServiceConfigVO();
        config.setQrCodeUrl("https://x/qr.png");
        config.setMobilePhone("18800000000");
        config.setLandlinePhone("0571-00000001");
        config.setDescription("工作日9:00-18:00");

        configController.customerServiceSet(config);

        ArgumentCaptor<DictReq> captor = ArgumentCaptor.forClass(DictReq.class);
        verify(dictDomain).dictSave(captor.capture());
        assertEquals(CUSTOMER_SERVICE_CONFIG_CODE, captor.getValue().getCode());
        JSONObject savedJson = JSONUtil.parseObj(captor.getValue().getValue());
        assertEquals("https://x/qr.png", savedJson.getStr("qrCodeUrl"));
        assertEquals("18800000000", savedJson.getStr("mobilePhone"));
        assertEquals("0571-00000001", savedJson.getStr("landlinePhone"));
        assertEquals("工作日9:00-18:00", savedJson.getStr("description"));
    }

    @Test
    @DisplayName("customerServiceSet: 全空也可保存, 空字段不产生 JSON 键")
    void customerServiceSetEmptyConfigShouldSaveEmptyJson() {
        configController.customerServiceSet(new CustomerServiceConfigVO());

        ArgumentCaptor<DictReq> captor = ArgumentCaptor.forClass(DictReq.class);
        verify(dictDomain).dictSave(captor.capture());
        assertEquals(CUSTOMER_SERVICE_CONFIG_CODE, captor.getValue().getCode());
        assertTrue(JSONUtil.parseObj(captor.getValue().getValue()).isEmpty());
    }

    @Test
    @DisplayName("supplierLoginInfoGet: 字典未配置返回全空对象")
    void supplierLoginInfoGetWithoutDictShouldReturnEmptyConfig() {
        when(dictDomain.dictVOByCode(SUPPLIER_LOGIN_INFO_CODE)).thenReturn(null);

        SupplierLoginInfoVO config = configController.supplierLoginInfoGet().getData();

        assertNotNull(config);
        assertNull(config.getSystemTitle());
        assertNull(config.getWorkspaceName());
        assertNull(config.getWorkspaceSubName());
        assertNull(config.getLogo());
    }

    @Test
    @DisplayName("supplierLoginInfoGet: 字典 JSON 还原各字段")
    void supplierLoginInfoGetShouldParseFields() {
        DictRes dictRes = new DictRes();
        dictRes.setValue("{\"systemTitle\":\"欢迎使用数字中台系统\",\"workspaceName\":\"数字中台AI工作台\","
                + "\"workspaceSubName\":\"长策综合监理·校验全控\",\"logo\":\"https://x/logo.png\"}");
        when(dictDomain.dictVOByCode(SUPPLIER_LOGIN_INFO_CODE)).thenReturn(dictRes);

        SupplierLoginInfoVO config = configController.supplierLoginInfoGet().getData();

        assertEquals("欢迎使用数字中台系统", config.getSystemTitle());
        assertEquals("数字中台AI工作台", config.getWorkspaceName());
        assertEquals("长策综合监理·校验全控", config.getWorkspaceSubName());
        assertEquals("https://x/logo.png", config.getLogo());
    }

    @Test
    @DisplayName("supplierLoginInfoGet: 字典值非法 JSON 兜底空对象, 不抛异常")
    void supplierLoginInfoGetWithBrokenJsonShouldReturnEmptyConfig() {
        DictRes dictRes = new DictRes();
        dictRes.setValue("not-a-json");
        when(dictDomain.dictVOByCode(SUPPLIER_LOGIN_INFO_CODE)).thenReturn(dictRes);

        SupplierLoginInfoVO config = configController.supplierLoginInfoGet().getData();

        assertNotNull(config);
        assertNull(config.getSystemTitle());
    }

    @Test
    @DisplayName("supplierLoginInfoSet: 各字段写入字典 1019")
    void supplierLoginInfoSetShouldSaveFields() {
        SupplierLoginInfoVO config = new SupplierLoginInfoVO();
        config.setSystemTitle("欢迎使用数字中台系统");
        config.setWorkspaceName("数字中台AI工作台");
        config.setWorkspaceSubName("长策综合监理·校验全控");
        config.setLogo("https://x/logo.png");

        configController.supplierLoginInfoSet(config);

        ArgumentCaptor<DictReq> captor = ArgumentCaptor.forClass(DictReq.class);
        verify(dictDomain).dictSave(captor.capture());
        assertEquals(SUPPLIER_LOGIN_INFO_CODE, captor.getValue().getCode());
        JSONObject savedJson = JSONUtil.parseObj(captor.getValue().getValue());
        assertEquals("欢迎使用数字中台系统", savedJson.getStr("systemTitle"));
        assertEquals("数字中台AI工作台", savedJson.getStr("workspaceName"));
        assertEquals("长策综合监理·校验全控", savedJson.getStr("workspaceSubName"));
        assertEquals("https://x/logo.png", savedJson.getStr("logo"));
    }

    @Test
    @DisplayName("supplierLoginInfoSet: 全空也可保存, 空字段不产生 JSON 键")
    void supplierLoginInfoSetEmptyConfigShouldSaveEmptyJson() {
        configController.supplierLoginInfoSet(new SupplierLoginInfoVO());

        ArgumentCaptor<DictReq> captor = ArgumentCaptor.forClass(DictReq.class);
        verify(dictDomain).dictSave(captor.capture());
        assertEquals(SUPPLIER_LOGIN_INFO_CODE, captor.getValue().getCode());
        assertTrue(JSONUtil.parseObj(captor.getValue().getValue()).isEmpty());
    }
}
