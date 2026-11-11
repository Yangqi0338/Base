package com.newzkl.platform.base.common.ddd.model.enums.finance;

import com.newzkl.platform.base.common.ddd.model.constant.FinanceErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum.AlterType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 算力结算枚举与错误码契约测试
 *
 * <p>码值落库后是线上契约, 用字面量钉死; AI 任务扣减/返还复用原有 23/24,
 * 不新增同义枚举, 错误码文案是端侧直接展示的口径</p>
 *
 * @author KC
 */
@DisplayName("算力结算: 码值与错误码契约钉死")
class ComputingSettlementEnumTest {

    @Test
    @DisplayName("码值契约: AI 任务扣减/返还复用 23/24, 算力充值 29")
    void alterTypeCodes_areStable() {
        assertEquals(23, AlterType.AI_TASK_DEDUCT.getCode());
        assertEquals(24, AlterType.AI_TASK_REFUND.getCode());
        assertEquals(29, AlterType.COMPUTING_RECHARGE.getCode());
    }

    @Test
    @DisplayName("错误码契约: 算力余额不足 2404")
    void computingBalanceNotEnough_contract() {
        assertEquals(2404, FinanceErrorCode.COMPUTING_BALANCE_NOT_ENOUGH.getCode());
        assertEquals("算力余额不足，请先充值", FinanceErrorCode.COMPUTING_BALANCE_NOT_ENOUGH.getMessage());
    }
}
