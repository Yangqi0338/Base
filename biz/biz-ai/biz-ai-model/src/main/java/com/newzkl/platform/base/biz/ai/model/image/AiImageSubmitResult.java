package com.newzkl.platform.base.biz.ai.model.image;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 生图供应商提交结果
 *
 * <p>承载提交受理后的供应商侧标识, 供任务落库留痕与后续回源查询</p>
 *
 * @author Reach
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AiImageSubmitResult {

    /**
     * 供应商任务号
     */
    private Long providerTaskId;

    /**
     * 供应商调用追踪号
     * @ext 供应商侧链路标识, 供排障核对
     */
    private String traceId;
}