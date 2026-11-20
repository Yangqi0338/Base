package com.newzkl.platform.base.common.ddd.model.enums.finance;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 服务套餐购买枚举契约测试
 *
 * @author KC
 */
@DisplayName("服务套餐购买枚举")
class ServicePackagePurchaseEnumTest {

    @Test
    @DisplayName("支付消费类型新增服务套餐")
    void shouldExposeServicePackageConsumeType() {
        assertEquals(13, EarningsEnum.ConsumeType.SERVICE_PACKAGE.getCode());
        assertEquals("服务套餐", EarningsEnum.ConsumeType.SERVICE_PACKAGE.getValue());
    }

    @Test
    @DisplayName("营销金变动类型新增服务套餐购买")
    void shouldExposeServicePackageAlterType() {
        assertEquals(35, PurseEnum.AlterType.SERVICE_PACKAGE_BUY.getCode());
        assertEquals("服务套餐购买", PurseEnum.AlterType.SERVICE_PACKAGE_BUY.getValue());
    }
}
