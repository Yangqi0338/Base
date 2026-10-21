package com.newzkl.platform.base.biz.order.action.task;

import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code OrderTaskJobHandler} 订单自动流转配置解析测试
 *
 * <p>2026-10-20 签字: 4 个独立配置项 (自动收货/自动完成/自动同意售后/售后超时关闭),
 * 兼容旧 {@code notRefund}; 未配置时缺省 7 天。纯 JUnit, 不启 Spring。</p>
 *
 * @author KC
 */
@DisplayName("订单自动流转配置解析")
class OrderTaskJobHandlerConfigTest {

    @Test
    @DisplayName("各 job 取各自独立配置项, 不再互相借用")
    void eachJobShouldUseOwnConfigItem() {
        OrderConfigVO config = new OrderConfigVO();
        config.setAutoReceive(3);
        config.setAutoComplete(5);
        config.setAutoAgreeRefund(2);
        config.setAutoCloseRefund(9);
        config.setNotRefund(100);

        assertEquals(3, OrderTaskJobHandler.resolveConfigDays(config, OrderTaskJobHandler.OrderConfigItem.AUTO_RECEIVE));
        assertEquals(5, OrderTaskJobHandler.resolveConfigDays(config, OrderTaskJobHandler.OrderConfigItem.AUTO_COMPLETE));
        assertEquals(2, OrderTaskJobHandler.resolveConfigDays(config, OrderTaskJobHandler.OrderConfigItem.AUTO_AGREE_REFUND));
        assertEquals(9, OrderTaskJobHandler.resolveConfigDays(config, OrderTaskJobHandler.OrderConfigItem.AUTO_CLOSE_REFUND));
    }

    @Test
    @DisplayName("新项未配置: 回退旧 notRefund (自动收货无旧口径, 直接默认)")
    void missingNewConfigShouldFallbackToLegacyNotRefund() {
        OrderConfigVO config = new OrderConfigVO();
        config.setNotRefund(15);

        assertEquals(15, OrderTaskJobHandler.resolveConfigDays(config, OrderTaskJobHandler.OrderConfigItem.AUTO_COMPLETE));
        assertEquals(15, OrderTaskJobHandler.resolveConfigDays(config, OrderTaskJobHandler.OrderConfigItem.AUTO_AGREE_REFUND));
        assertEquals(15, OrderTaskJobHandler.resolveConfigDays(config, OrderTaskJobHandler.OrderConfigItem.AUTO_CLOSE_REFUND));
        assertEquals(OrderTaskJobHandler.DEFAULT_ORDER_CONFIG_DAYS,
                OrderTaskJobHandler.resolveConfigDays(config, OrderTaskJobHandler.OrderConfigItem.AUTO_RECEIVE));
    }

    @Test
    @DisplayName("显式配置优先于旧 notRefund")
    void explicitConfigShouldWinOverLegacy() {
        OrderConfigVO config = new OrderConfigVO();
        config.setNotRefund(30);
        config.setAutoComplete(4);

        assertEquals(4, OrderTaskJobHandler.resolveConfigDays(config, OrderTaskJobHandler.OrderConfigItem.AUTO_COMPLETE));
        assertEquals(30, OrderTaskJobHandler.resolveConfigDays(config, OrderTaskJobHandler.OrderConfigItem.AUTO_CLOSE_REFUND));
    }

    @Test
    @DisplayName("配置为空: 全部回退默认天数")
    void nullConfigShouldUseDefaults() {
        assertEquals(OrderTaskJobHandler.DEFAULT_ORDER_CONFIG_DAYS,
                OrderTaskJobHandler.resolveConfigDays(null, OrderTaskJobHandler.OrderConfigItem.AUTO_AGREE_REFUND));
        assertEquals(OrderTaskJobHandler.DEFAULT_ORDER_CONFIG_DAYS,
                OrderTaskJobHandler.resolveConfigDays(new OrderConfigVO(), OrderTaskJobHandler.OrderConfigItem.AUTO_CLOSE_REFUND));
    }
}
