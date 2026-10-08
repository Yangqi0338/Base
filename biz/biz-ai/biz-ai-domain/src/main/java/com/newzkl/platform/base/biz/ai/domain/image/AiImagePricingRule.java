package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImagePrice;
import com.newzkl.platform.base.biz.ai.model.image.AiImagePricing;

/**
 * 生图按张计费规则
 *
 * <p>场景图与白底图按出图张数计费; 商品详情页(商详套图)按商详套图单价 × 张数计费。
 * 合计与计费张数同源, 保证日志、对账与扣费口径一致</p>
 */
public final class AiImagePricingRule {

    private AiImagePricingRule() {
    }

    /**
     * 合计任务定价
     *
     * @param command 绘制指令(携带出图张数)
     * @param pricing 各档单张定价
     * @return 任务定价快照
     */
    public static AiImagePrice quote(AiImageDrawCommand command, AiImagePricing pricing) {
        return switch (command.getScene()) {
            case SCENE, WHITE_BG -> pricing.scene().price().times(count(command.getCount()));
            case SUIT -> pricing.suit().price().times(count(command.getCount()));
        };
    }

    /**
     * 计费张数
     *
     * @param command 绘制指令
     * @return 该任务实际产出并计费的图片张数
     */
    public static int quantity(AiImageDrawCommand command) {
        return switch (command.getScene()) {
            case SCENE, WHITE_BG, SUIT -> count(command.getCount());
        };
    }

    /**
     * 张数兜底(空视为 0)
     *
     * @param value 张数
     * @return 非负张数
     */
    private static int count(Integer value) {
        return value != null && value > 0 ? value : 0;
    }
}