package com.newzkl.platform.base.biz.ai.model.image;

import com.newzkl.platform.base.biz.ai.model.task.AiTaskStatus;
import com.newzkl.platform.base.common.core.model.money.Money;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 生图任务结果
 */
public record AiImageTaskRes(
        /**
         * 本平台任务号
         */
        String taskNo,
        /**
         * 场景卡片
         */
        AiImageScene scene,
        /**
         * 任务状态
         */
        AiTaskStatus status,
        /**
         * 状态展示名
         */
        String statusName,
        /**
         * 生成图片地址列表
         * @ext 取转存后的我方存储地址; 生成中/转存中/失败为空
         */
        List<String> imageUrls,
        /**
         * 失败原因
         */
        String errorMsg,
        /**
         * 冻结消耗快照
         */
        Money cost,
        /**
         * 创建时间
         */
        LocalDateTime createTime) {
}
