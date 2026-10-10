package com.newzkl.platform.base.biz.ai.model.task;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.newzkl.platform.base.common.core.model.enums.IEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * AI 生成任务状态
 *
 * <p>任务在本平台的流转态; 供应商侧生成态另由 providerStatus 快照承载</p>
 */
@Getter
@AllArgsConstructor
public enum AiTaskStatus implements IEnum<Integer> {

    /** 已落库待扣减/提交 */
    PENDING(0, "待生成"),
    /** 已扣减并提交供应商, 生成中 */
    GENERATING(1, "生成中"),
    /** 已出图待转存我方存储 */
    STORING(4, "转存中"),
    /** 生成成功 */
    SUCCESS(2, "生成成功"),
    /** 生成失败(含审核不通过与超时) */
    FAILED(3, "生成失败"),
    /** 视频已领取首次提交权 */
    SUBMITTING(5, "提交中"),
    /** 视频受理状态待核对 */
    ACCEPTANCE_UNKNOWN(6, "受理待核对"),
    /** 视频交付需要人工复核 */
    DELIVERY_REVIEW(7, "交付待核对"),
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
    public static AiTaskStatus getByCode(Integer code) {
        return Arrays.stream(values())
                .filter(it -> it.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }

    /**
     * 是否终态
     *
     * @return 成功或失败均为终态
     */
    public boolean isTerminal() {
        return this == SUCCESS || this == FAILED;
    }
}
