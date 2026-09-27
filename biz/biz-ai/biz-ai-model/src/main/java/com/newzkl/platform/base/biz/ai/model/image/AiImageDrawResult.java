package com.newzkl.platform.base.biz.ai.model.image;

import java.util.List;

/**
 * 生图供应商查询结果
 *
 * @param status         供应商任务状态
 * @param imageUrls      生成图片地址列表
 * @param providerStatus 供应商原始状态值
 * @param detailJson     供应商原始结果 JSON
 * @param errorMsg       失败原因
 */
public record AiImageDrawResult(
        AiImageDrawStatus status,
        List<String> imageUrls,
        Integer providerStatus,
        String detailJson,
        String errorMsg) {
}
