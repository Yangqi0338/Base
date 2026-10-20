package com.newzkl.platform.base.biz.order.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 结算单类型
 *
 * <p>区分正常结算单与售后冲正产生的反向结算单。反向结算单金额为负,
 * 通过 {@code reverse_of_record_id} 关联原结算单, 二者净额即为实际应结额。
 * 落库为 {@code settle_record.record_type} 整型编码, 不参与 MyBatis 枚举映射,
 * 由 DO/DTO 以 {@link Integer} 承载。</p>
 *
 * @author KC
 */
@Getter
@AllArgsConstructor
public enum SettleRecordTypeEnum {

    /**
     * 正常结算单 (商品/运费正向汇总)
     */
    NORMAL(0, "正常结算单"),
    /**
     * 反向结算单 (售后冲正, 金额为负)
     */
    REVERSE(1, "反向结算单"),
    ;

    /**
     * 落库编码
     */
    private final Integer code;
    /**
     * 中文描述
     */
    private final String value;

    /**
     * 按编码匹配枚举
     *
     * @param code 落库编码
     * @return 匹配的枚举, 未匹配返回 null
     */
    public static SettleRecordTypeEnum getByCode(Integer code) {
        return Arrays.stream(values())
                .filter(it -> it.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
