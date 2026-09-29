package com.newzkl.platform.base.biz.ai.model.image;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 生图供应商任务状态
 *
 * <p>与供应商返回的状态值对齐, 由供应商通道实现负责映射</p>
 */
@Getter
@AllArgsConstructor
public enum AiImageDrawStatus {

    /** 生成中 */
    GENERATING("生成中"),
    /** 生成成功 */
    SUCCESS("生成成功"),
    /** 生成失败 */
    FAILED("生成失败"),
    /** 安全审核不通过 */
    REVIEW_REJECTED("安全审核不通过"),
    ;

    /**
     * 状态展示名
     */
    private final String value;
}
