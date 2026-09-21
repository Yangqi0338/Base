package com.newzkl.platform.base.common.core.ai.model.enums;

/**
 * AI 向量集合枚举（collection 名的唯一来源，向量库装配、文档实体与检索策略共用）
 *
 * @author KC
 */
public enum AiCollectionEnum {

    /** 商品向量集合（多模态模型，文本与图片同一向量空间） */
    SPU_POSTS("spu_posts"),

    /** 用户意图向量集合（文本模型） */
    USER_THINK_POSTS("user_think_posts"),
    ;

    private final String code;

    AiCollectionEnum(String code) {
        this.code = code;
    }

    /**
     * collection 名
     *
     * @return Qdrant collection 名
     */
    public String getCode() {
        return code;
    }
}