package com.newzkl.platform.base.biz.ai.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * AI Agent 类型枚举
 *
 * @author KC
 */
@Getter
@AllArgsConstructor
public enum AiAgentType implements IEnum<Integer> {

    /** BI 助理（各身份通用，查数据库生成报表） */
    BI_ASSISTANT(1, "bi", "BI 助理"),
    /** 选品助手（渠道商） */
    SELECTION(2, "selection", "选品助手"),
    /** 购物导购（会员） */
    SHOPPING_GUIDE(3, "shopping", "购物导购"),
    /** 上品助手（供应商） */
    LISTING(4, "listing", "上品助手"),
    /** 通用助理（各身份兜底） */
    GENERAL_ASSISTANT(5, "assistant", "通用助理"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    /** URL 路径片段（/ai/{pathPrefix}/chat/stream） */
    private final String pathPrefix;
    private final String value;

    public static AiAgentType getByCode(Integer code) {
        for (AiAgentType t : values()) {
            if (t.code.equals(code)) return t;
        }
        return GENERAL_ASSISTANT;
    }

    public static AiAgentType getByPrefix(String prefix) {
        for (AiAgentType t : values()) {
            if (t.pathPrefix.equalsIgnoreCase(prefix)) return t;
        }
        return null;
    }
}
