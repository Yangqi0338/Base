package com.newzkl.platform.base.common.ddd.model.enums.market;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.common.ddd.model.constant.RedemptionCodeErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 兑换码枚举契约测试
 *
 * <p>锁定批次状态、券码状态、关联类型的落库编码与错误码</p>
 */
@DisplayName("兑换码枚举")
class RedemptionCodeEnumTest {

    @Test
    @DisplayName("批次状态与券码状态编码固定")
    void shouldExposeStateCodes() {
        assertEquals(1, RedemptionCodeEnum.BatchState.ACTIVE.getCode());
        assertEquals(2, RedemptionCodeEnum.BatchState.ENDED.getCode());
        assertEquals(3, RedemptionCodeEnum.BatchState.CANCELLED.getCode());

        assertEquals(1, RedemptionCodeEnum.CodeState.UNUSED.getCode());
        assertEquals(2, RedemptionCodeEnum.CodeState.USED.getCode());
        assertEquals(3, RedemptionCodeEnum.CodeState.EXPIRED.getCode());
        assertEquals(4, RedemptionCodeEnum.CodeState.CANCELLED.getCode());
    }

    @Test
    @DisplayName("关联类型编码为企业服务")
    void shouldExposeRelationTypeCode() {
        assertEquals("enterprise_service", RedemptionCodeEnum.RelationType.ENTERPRISE_SERVICE.getCode());
    }

    @Test
    @DisplayName("枚举按 code 序列化")
    void shouldSerializeByCode() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        assertEquals("1", objectMapper.writeValueAsString(RedemptionCodeEnum.BatchState.ACTIVE));
        assertEquals("2", objectMapper.writeValueAsString(RedemptionCodeEnum.CodeState.USED));
        assertEquals("\"enterprise_service\"",
                objectMapper.writeValueAsString(RedemptionCodeEnum.RelationType.ENTERPRISE_SERVICE));
    }

    @Test
    @DisplayName("错误码号段与文案可用")
    void shouldExposeErrorCodes() {
        assertEquals(2700, RedemptionCodeErrorCode.CODE_NOT_FOUND.getCode());
        assertEquals(2705, RedemptionCodeErrorCode.BATCH_NOT_ACTIVE.getCode());
        assertNotNull(RedemptionCodeErrorCode.CODE_USED.getMessage());
    }
}
