package com.newzkl.platform.base.common.ddd.model.enums.market;

import com.newzkl.platform.base.common.ddd.model.constant.PackageErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * 套餐购买枚举契约测试
 *
 * <p>码值是流水与错误码的线上契约, 用字面量钉死, 防止误改导致存量数据错位</p>
 */
@DisplayName("套餐购买枚举: 码值与文案契约")
class PackagePurchaseEnumTest {

    @Test
    @DisplayName("流水类型: PACKAGE_BUY=30, PACKAGE_GIFT=31")
    void alterTypeCodes_areStable() {
        assertEquals(30, PurseEnum.AlterType.PACKAGE_BUY.getCode());
        assertEquals(31, PurseEnum.AlterType.PACKAGE_GIFT.getCode());
        assertFalse(PurseEnum.AlterType.PACKAGE_BUY.getValue().isBlank());
        assertFalse(PurseEnum.AlterType.PACKAGE_GIFT.getValue().isBlank());
    }

    @Test
    @DisplayName("错误码: PACKAGE_PURCHASE_LIMIT_EXCEEDED=2505")
    void purchaseLimitErrorCode_isStable() {
        assertEquals(2505, PackageErrorCode.PACKAGE_PURCHASE_LIMIT_EXCEEDED.getCode());
        assertFalse(PackageErrorCode.PACKAGE_PURCHASE_LIMIT_EXCEEDED.getMessage().isBlank());
    }
}
