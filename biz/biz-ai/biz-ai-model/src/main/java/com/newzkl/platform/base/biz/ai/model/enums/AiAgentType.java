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

    /** 经营助手（各身份通用，查数据库生成报表） */
    BI_ASSISTANT(1, "bi", "经营助手",
            "你好，我是经营助手。你可以用自然语言问我经营数据，比如「本月各品类销售额排行」「上周新增供应商数量」，我会生成报表并解读。"),
    /** 选品助手（渠道商） */
    SELECTION(2, "selection", "选品助手",
            "你好，我是选品助手。告诉我你的目标客群、品类方向或价格带，比如「适合学生党的百元内夏季 T 恤」，我会从商品库检索并给出推荐。"),
    /** 购物导购（会员） */
    SHOPPING_GUIDE(3, "shopping", "购物导购",
            "你好，我是购物导购。说说你想买什么、预算多少、给谁用，我来帮你挑合适的商品。"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    /** URL 路径片段（/ai/chat/{pathPrefix}） */
    private final String pathPrefix;
    private final String value;
    /** 静态开场白（不调 AI，省 token，由 /ai/chat/opening 返回） */
    private final String opening;

    /**
     * 按 code 取枚举
     *
     * @param code 枚举 code
     * @return 命中枚举，未命中返回 null
     */
    public static AiAgentType getByCode(Integer code) {
        for (AiAgentType t : values()) {
            if (t.code.equals(code)) return t;
        }
        return null;
    }

    public static AiAgentType getByPrefix(String prefix) {
        for (AiAgentType t : values()) {
            if (t.pathPrefix.equalsIgnoreCase(prefix)) return t;
        }
        return null;
    }
}
