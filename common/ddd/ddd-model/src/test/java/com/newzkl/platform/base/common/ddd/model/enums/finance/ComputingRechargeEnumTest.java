package com.newzkl.platform.base.common.ddd.model.enums.finance;

import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum.ConsumeType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum.PayType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum.AlterType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 算力充值枚举契约测试
 *
 * <p>数值码是线上契约 (支付单 consume_type / 流水 alter_type 落库值), 断言用字面量钉死,
 * 防止误改导致存量数据错位; isRecharge 白名单决定充值上下限约束是否生效, 属于行为关键点</p>
 *
 * @author KC
 */
@DisplayName("算力充值枚举: 码值 + isRecharge 白名单契约钉死")
class ComputingRechargeEnumTest {

    @Test
    @DisplayName("码值契约: ConsumeType.COMPUTING_RECHARGE=11, AlterType.COMPUTING_RECHARGE=29")
    void codes_areStable() {
        assertEquals(11, ConsumeType.COMPUTING_RECHARGE.getCode());
        assertEquals(29, AlterType.COMPUTING_RECHARGE.getCode());
    }

    @Test
    @DisplayName("isRecharge: 算力充值受单笔充值上下限约束")
    void computingRecharge_isRecharge() {
        assertTrue(ConsumeType.COMPUTING_RECHARGE.isRecharge());
    }

    @Test
    @DisplayName("算力套餐消费类型: 12, 不受金额充值上下限约束")
    void computingPackage_shouldNotBeRecharge() {
        assertEquals(12, ConsumeType.COMPUTING_PACKAGE.getCode());
        assertFalse(ConsumeType.COMPUTING_PACKAGE.isRecharge());
    }

    @Test
    @DisplayName("支付方式契约: 营销金余额独立为 6, 不复用采购金 3")
    void payType_shouldSeparateMarketingFromPurchase() {
        assertEquals(3, PayType.PURCHASE.getCode());
        assertEquals(6, PayType.MARKETING.getCode());
    }
}
