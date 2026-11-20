package com.newzkl.platform.base.common.ddd.model.enums.account;

import com.newzkl.platform.base.common.ddd.model.constant.EntitlementErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 账号权益枚举与错误码契约测试
 *
 * @author KC
 */
@DisplayName("账号权益枚举")
class EntitlementEnumTest {

    @Test
    @DisplayName("权益状态按固定编码落库")
    void shouldMapStateCodes() {
        assertEquals(1, EntitlementEnum.State.ACTIVE.getCode());
        assertEquals(2, EntitlementEnum.State.EXPIRED.getCode());
        assertEquals(3, EntitlementEnum.State.CANCELLED.getCode());
    }

    @Test
    @DisplayName("权益场景包含企业服务")
    void shouldExposeEnterpriseServicePlanType() {
        assertEquals("enterprise_service", PrivilegeEnum.PlanType.ENTERPRISE_SERVICE.getCode());
    }

    @Test
    @DisplayName("权益错误码号段与文案可用")
    void shouldExposeEntitlementErrorCodes() {
        assertEquals(2600, EntitlementErrorCode.ENTITLEMENT_INVALID.getCode());
        assertNotNull(EntitlementErrorCode.ENTITLEMENT_LEVEL_CHANGE_UNSUPPORTED.getMessage());
    }
}
