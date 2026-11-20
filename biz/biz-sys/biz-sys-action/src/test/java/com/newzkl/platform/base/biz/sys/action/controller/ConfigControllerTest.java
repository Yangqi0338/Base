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
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 平台订单配置回环测试
 *
 * <p>字典 {@code ORDER_CONFIG} 中充值上下限按<b>分</b>存储。{@code orderGet → orderSet} 回环
 * (中间经 Jackson HTTP 出参/入参) 后必须保持 cent 不变, 不得因 Money 序列化成元而放大 100 倍。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("订单配置分口径回环")
class ConfigControllerTest {

    private static final long ORDER_CONFIG_CODE = DictEnum.Key.ORDER_CONFIG.getCode();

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
}
