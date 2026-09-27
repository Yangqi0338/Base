package com.newzkl.platform.base.biz.ai.model.calllog;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * AI 调用日志状态
 *
 * <p>与运营日志原型对齐; 重试不单列状态, 由日志行的 retried 标记承载</p>
 */
@Getter
@AllArgsConstructor
public enum AiTaskCallLogStatus implements IEnum<Integer> {

    /** 调用成功 */
    SUCCESS(1, "成功"),
    /** 调用失败 */
    FAILED(2, "失败"),
    /** 调用超时 */
    TIMEOUT(3, "超时"),
    /** 内容审核拦截 */
    REVIEW_BLOCKED(4, "审核拦截"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    private final String value;

    /**
     * 按状态码取枚举
     *
     * @param code 状态码
     * @return 匹配枚举, 未匹配返回 null
     */
    public static AiTaskCallLogStatus getByCode(Integer code) {
        return Arrays.stream(values())
                .filter(it -> it.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
