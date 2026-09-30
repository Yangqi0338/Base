package com.newzkl.platform.base.biz.ai.model.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 模型运行状态
 */
@Getter
@AllArgsConstructor
public enum AiModelStatus {

    /** 运行中 */
    RUNNING(1, "运行中");

    /**
     * 状态码
     */
    private final Integer code;

    /**
     * 状态名称
     */
    private final String value;
}