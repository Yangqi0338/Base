package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;

/**
 * 图片设计生图结果
 *
 * @param taskNo   本平台任务号
 * @param status   任务状态
 * @param imageUrl 平台存储图片地址
 * @param width    图片宽度
 * @param height   图片高度
 * @param alt      替代文本
 * @param cost     本次消耗算力
 * @param balance  扣减后算力余额
 * @param message  提示文案
 */
public record AiImageDesignResult(
        String taskNo,
        AiEnum.TaskStatus status,
        String imageUrl,
        Integer width,
        Integer height,
        String alt,
        Long cost,
        Long balance,
        String message
) {
}
