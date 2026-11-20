package com.newzkl.platform.base.biz.market.domain.market.support;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 兑换码券码生成器测试
 */
@DisplayName("兑换码券码生成器")
class RedemptionCodeGeneratorTest {

    private final RedemptionCodeGenerator generator = new RedemptionCodeGenerator();

    @Test
    @DisplayName("券码为16位且只含允许的字符")
    void shouldGenerateAllowedCode() {
        for (int i = 0; i < 1000; i++) {
            String code = generator.generate();
            assertEquals(16, code.length());
            assertTrue(code.matches("[A-HJKMNP-Z2-9]{16}"), "券码含非法字符: " + code);
        }
    }

    @Test
    @DisplayName("批量生成券码互不重复")
    void shouldGenerateDistinctCodes() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            codes.add(generator.generate());
        }
        assertEquals(1000, codes.size());
    }
}
