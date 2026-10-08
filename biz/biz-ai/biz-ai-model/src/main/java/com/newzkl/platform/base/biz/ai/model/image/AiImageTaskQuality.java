package com.newzkl.platform.base.biz.ai.model.image;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 生图质量档位
 *
 * <p>供应商按档位匹配生成效果与模型成本, 序列化按供应商质量码</p>
 */
@Getter
@AllArgsConstructor
public enum AiImageTaskQuality {

    /** 均衡 */
    BALANCED(1, "均衡"),
    /** 效果更优 */
    PRO(2, "效果更优"),
    ;

    /**
     * 供应商质量码
     */
    @JsonValue
    private final Integer code;

    /**
     * 档位展示名
     */
    private final String value;

    /**
     * 按质量码取枚举
     *
     * @param code 质量码
     * @return 匹配枚举, 未匹配返回 null
     */
    public static AiImageTaskQuality getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        return Arrays.stream(values())
                .filter(it -> it.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}