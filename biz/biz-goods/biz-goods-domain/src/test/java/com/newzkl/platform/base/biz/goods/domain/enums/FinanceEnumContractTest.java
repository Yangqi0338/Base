package com.newzkl.platform.base.biz.goods.domain.enums;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 财务枚举出参/常量口径测试
 *
 * <p>用户裁决 (94, task-24) 两项：</p>
 * <ul>
 *   <li>{@code EarningsEnum.DataType} 补 {@code @JsonValue}，与 {@code SettleType} 一致 ——
 *       出参应为 code（0/1），而非枚举名或 ordinal；</li>
 *   <li>核对 {@code PurseEnum.AlterType} 的 22 ({@code CHANNEL_SETTLE}) 是否缺失 —— 本测试锁定其存在。</li>
 * </ul>
 *
 * <p>纯 JUnit + Jackson，不启动 Spring。</p>
 *
 * @author KC
 */
@DisplayName("财务枚举口径")
class FinanceEnumContractTest {

    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * 结算周期类型序列化为 code
     *
     * @throws Exception JSON 处理异常
     */
    @Test
    @DisplayName("EarningsEnum.DataType: 序列化为 code (0/1)")
    void dataType_shouldSerializeAsCode() throws Exception {
        assertEquals("0", mapper.writeValueAsString(EarningsEnum.DataType.MONTH_ONLY));
        assertEquals("1", mapper.writeValueAsString(EarningsEnum.DataType.GOODS_AUDIT));
    }

    /**
     * 结算周期类型可由 code 反序列化
     *
     * @throws Exception JSON 处理异常
     */
    @Test
    @DisplayName("EarningsEnum.DataType: 按 code 反序列化")
    void dataType_shouldDeserializeByCode() throws Exception {
        assertEquals(EarningsEnum.DataType.GOODS_AUDIT,
                mapper.readValue("1", EarningsEnum.DataType.class));
    }

    /**
     * 动账类型 22 (渠道商订单结算) 存在，且 code 唯一
     */
    @Test
    @DisplayName("PurseEnum.AlterType: CHANNEL_SETTLE=22 存在")
    void alterType_channelSettleShouldExist() {
        assertEquals(22, PurseEnum.AlterType.CHANNEL_SETTLE.getCode());
        assertEquals("渠道商订单结算", PurseEnum.AlterType.CHANNEL_SETTLE.getValue());
    }
}
