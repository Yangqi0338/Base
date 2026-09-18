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
    BI_ASSISTANT(1, "bi", "BI 助理",
            "你好，我是 BI 数据助理。你可以用自然语言问我经营数据，比如「本月各品类销售额排行」「上周新增供应商数量」，我会生成报表并解读。"),
    /** 选品助手（渠道商） */
    SELECTION(2, "selection", "选品助手",
            "你好，我是选品助手。告诉我你的目标客群、品类方向或价格带，比如「适合学生党的百元内夏季 T 恤」，我会从商品库检索并给出推荐。"),
    /** 购物导购（会员） */
    SHOPPING_GUIDE(3, "shopping", "购物导购",
            "你好，我是购物导购。说说你想买什么、预算多少、给谁用，我来帮你挑合适的商品。"),
    /** 上品助手（供应商） */
    LISTING(4, "listing", "上品助手",
            "你好，我是上品助手。把商品信息发给我（标题、卖点、参数、图片链接），我来帮你生成完整的商品详情文案。"),
    /** 通用助理（各身份兜底） */
    GENERAL_ASSISTANT(5, "assistant", "通用助理",
            "你好，我是平台智能助理，可以解答平台使用和供应链流程相关问题。请问有什么可以帮你？"),
    ;

    @EnumValue
    @JsonValue
    private final Integer code;
    /** URL 路径片段（/ai/{pathPrefix}/chat/stream） */
    private final String pathPrefix;
    private final String value;
    /** 静态开场白（不调 AI，省 token，由 /ai/opening 返回） */
    private final String opening;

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
