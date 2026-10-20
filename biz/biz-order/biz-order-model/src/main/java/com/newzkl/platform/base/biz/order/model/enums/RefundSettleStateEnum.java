package com.newzkl.platform.base.biz.order.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 退款时点对应的结算状态
 *
 * <p>售后通过时按该状态决定供应商侧动作:
 * {@link #NONE} 无动作; {@link #WAIT_SETTLE} 撤销待结算行;
 * {@link #SETTLED} 生成次日反向结算单 (见 {@code createReverseSettle})。</p>
 *
 * @author KC
 */
@Getter
@AllArgsConstructor
public enum RefundSettleStateEnum {

    /**
     * 无结算单: 该订单/SKU 尚无任何待结算或结算记录
     */
    NONE(0, "无结算单"),
    /**
     * 待结算: 存在 settle_state=0 的待结算行, 尚未生成结算单
     */
    WAIT_SETTLE(1, "待结算"),
    /**
     * 已结算: 存在 settle_state=1 且已关联结算单的待结算行
     */
    SETTLED(2, "已结算"),
    ;

    /**
     * 状态编码
     */
    private final Integer code;
    /**
     * 中文描述
     */
    private final String value;

    /**
     * 按编码匹配枚举
     *
     * @param code 状态编码
     * @return 匹配的枚举, 未匹配返回 null
     */
    public static RefundSettleStateEnum getByCode(Integer code) {
        return Arrays.stream(values())
                .filter(it -> it.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
