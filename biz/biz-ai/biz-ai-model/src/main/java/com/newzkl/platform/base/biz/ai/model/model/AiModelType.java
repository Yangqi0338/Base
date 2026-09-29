package com.newzkl.platform.base.biz.ai.model.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * AI 模型能力类型
 */
@Getter
@AllArgsConstructor
public enum AiModelType {

    /** 生图 */
    IMAGE("生图"),
    /** 生视频 */
    VIDEO("生视频");

    /**
     * 类型展示名
     */
    private final String value;
}