package com.newzkl.platform.base.biz.ai.model.task;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * AI 生成任务业务类型
 *
 * <p>任务与调用日志共用一张表, 按类型区分生图/生视频等产出介质</p>
 */
@Getter
@AllArgsConstructor
public enum AiTaskBizType {

    /** 生图 */
    IMAGE("生图"),
    /** 生视频 */
    VIDEO("生视频"),
    ;

    /**
     * 类型展示名
     */
    private final String value;
}
