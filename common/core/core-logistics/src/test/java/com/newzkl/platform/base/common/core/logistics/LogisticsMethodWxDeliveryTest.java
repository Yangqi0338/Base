package com.newzkl.platform.base.common.core.logistics;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 快递公司微信运力 id 回填测试
 *
 * <p>只读 classpath 编码表与快照, 不调快递100 / 微信</p>
 *
 * @author KC
 */
@DisplayName("快递公司微信运力 id")
class LogisticsMethodWxDeliveryTest {

    @Test
    @DisplayName("按快递100 编码取微信运力 id")
    void shouldMapByCode() {
        assertEquals("YD", LogisticsMethod.wxDeliveryId("yunda"));
        assertEquals("ANEKY", LogisticsMethod.wxDeliveryId("annengwuliu"));
        assertEquals("DBLKY", LogisticsMethod.wxDeliveryId("debangwuliu"));
    }

    @Test
    @DisplayName("按发货单中文名取: 名称不一致的公司靠快照对上")
    void shouldMapByName() {
        assertEquals("YD", LogisticsMethod.wxDeliveryId("韵达快递"));
        assertEquals("JD", LogisticsMethod.wxDeliveryId("京东物流"));
        assertEquals("SF", LogisticsMethod.wxDeliveryId("顺丰"));
    }

    @Test
    @DisplayName("公司对象带回微信运力 id, 未登记为 null")
    void companyShouldCarryWxDeliveryId() {
        assertEquals("ZTO", LogisticsMethod.company("zhongtong").getWxDeliveryId());
        LogisticsCompany unmapped = LogisticsMethod.companies("").stream()
                .filter(c -> c.getWxDeliveryId() == null)
                .findFirst().orElseThrow();
        assertNull(unmapped.getWxDeliveryId());
    }

    @Test
    @DisplayName("无法识别或未登记返回 null")
    void shouldReturnNullForUnknown() {
        assertNull(LogisticsMethod.wxDeliveryId(null));
        assertNull(LogisticsMethod.wxDeliveryId(""));
        assertNull(LogisticsMethod.wxDeliveryId("完全不存在的快递公司XYZ"));
    }

    @Test
    @DisplayName("顺丰判定")
    void shouldDetectShunfeng() {
        assertTrue(LogisticsMethod.isShunfeng("SF"));
        assertFalse(LogisticsMethod.isShunfeng("YD"));
        assertFalse(LogisticsMethod.isShunfeng(null));
    }
}
