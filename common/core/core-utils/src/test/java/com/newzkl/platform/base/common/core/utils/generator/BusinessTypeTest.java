package com.newzkl.platform.base.common.core.utils.generator;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * BusinessType 订单族发号器口径测试
 *
 * @author KC
 */
class BusinessTypeTest {

    /**
     * 订单族必须走日期时间发号器, 保证单号可读
     */
    @Test
    void orderUsesDateTimeGenerator() {
        assertTrue(BusinessType.ORDER.getGenerator() instanceof DateTimeGenerator, "ORDER 应为 DateTimeGenerator");
        assertTrue(BusinessType.ORDER_SKU.getGenerator() instanceof DateTimeGenerator, "ORDER_SKU 应为 DateTimeGenerator");
    }

    /**
     * 生成单号带业务前缀与时间数字段
     */
    @Test
    void generatedOrderNoHasPrefixAndDigits() {
        String code = BusinessCodeUtil.generate(BusinessType.ORDER);
        assertNotNull(code);
        assertTrue(code.startsWith("O"), "应含前缀 O, 实际: " + code);
        assertTrue(code.length() > 10, "含时间戳应较长, 实际: " + code);
        System.out.println("ORDER 单号样例: " + code);

        String skuCode = BusinessCodeUtil.generate(BusinessType.ORDER_SKU);
        assertTrue(skuCode.startsWith("OSK"), "应含前缀 OSK, 实际: " + skuCode);
        System.out.println("ORDER_SKU 单号样例: " + skuCode);
    }

    /**
     * 门店样式编码使用两位年份且不包含毫秒
     */
    @Test
    void storeStyleCodeUsesCompactDate() {
        String code = BusinessCodeUtil.generate(BusinessType.STORE_STYLE);
        assertTrue(code.matches("STS\\d{16}"), "门店样式编码应含紧凑时间与序列号, 实际: " + code);
    }

    /**
     * 模板编码必须在业务前缀后放置四位身份混入码，并移除普通序列尾码
     */
    @Test
    void storeStyleTemplateCodeUsesIdentityMixBeforeCompactDate() {
        String code = BusinessCodeUtil.generate(BusinessType.STORE_STYLE_TEMPLATE, null,
                new Object() {
                    public Long getCreatorId() { return 1L; }
                    public String getClient() { return "CHANNEL"; }
                });
        assertTrue(code.matches("STT[a-z0-9]{4}\\d{12}"),
                "模板编码应为 STT + 4位身份混入码 + 12位短日期时间, 实际: " + code);
    }

    /**
     * SPU 编码为 P + yyMMddHHmm + 2 位序列
     */
    @Test
    void spuCodeUsesShortDateTimeAndTwoDigitSequence() {
        String code = BusinessCodeUtil.generate(BusinessType.SPU);
        assertTrue(code.matches("P\\d{12}"), "SPU 编码应为 P + 12 位数字, 实际: " + code);
        LocalDateTime.parse(code.substring(1, 11), DateTimeFormatter.ofPattern("yyMMddHHmm"));
        System.out.println("SPU 编码样例: " + code);
    }

    /**
     * 日期生成器接受自定义格式与默认序列位数
     */
    @Test
    void dateTimeGeneratorAcceptsCustomFormatAndSequenceLength() {
        DateTimeGenerator generator = new DateTimeGenerator("yyyyMMdd", 2);
        String code = generator.nextUUID();
        assertTrue(code.matches("\\d{10}"), "应为 8 位日期 + 2 位序列, 实际: " + code);
    }

    /**
     * 序列号超出指定位数时拒绝生成, 防止编码长度漂移
     */
    @Test
    void dateTimeGeneratorRejectsSequenceOverflow() {
        DateTimeGenerator generator = new DateTimeGenerator("yyyy", 1);
        for (int i = 0; i < 9; i++) {
            generator.nextUUID();
        }
        assertThrows(IllegalStateException.class, generator::nextUUID);
    }
}
