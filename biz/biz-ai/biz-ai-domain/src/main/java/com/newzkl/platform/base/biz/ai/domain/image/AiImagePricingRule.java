package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImagePrice;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitSpec;

/**
 * 生图按张计费规则
 *
 * <p>先按场景与质量档解析出价格档位, 再以该档单张价 × 出图张数合计;
 * 合计与计费张数同源, 保证日志、对账与扣费口径一致</p>
 */
public final class AiImagePricingRule {

    private AiImagePricingRule() {
    }

    /**
     * 按场景与参数解析价格档位
     *
     * <p>场景图与白底图单档; 商详套图按质量档取均衡或专业, 未指定按专业</p>
     *
     * @param command 绘制指令
     * @return 价格档位编码
     */
    public static AiEnum.MediaPriceCode priceCode(AiImageDrawCommand command) {
        return switch (command.getScene()) {
            case SCENE -> AiEnum.MediaPriceCode.SCENE;
            case WHITE_BG -> AiEnum.MediaPriceCode.WHITE_BG;
            case SUIT -> command.getSuit() != null
                    && command.getSuit().getTaskQuality() == AiEnum.ImageTaskQuality.BALANCED
                    ? AiEnum.MediaPriceCode.SUIT_BALANCED : AiEnum.MediaPriceCode.SUIT_PRO;
        };
    }

    /**
     * 合计任务定价
     *
     * @param unitPrice 该档单张定价
     * @param command   绘制指令(携带出图张数)
     * @return 任务定价快照
     */
    public static AiImagePrice quote(AiImagePrice unitPrice, AiImageDrawCommand command) {
        return unitPrice.times(quantity(command));
    }

    /**
     * 计费张数
     *
     * <p>商详套图按出图类型的张数合计, 其余场景取通用出图张数</p>
     *
     * @param command 绘制指令
     * @return 该任务实际产出并计费的图片张数
     */
    public static int quantity(AiImageDrawCommand command) {
        return switch (command.getScene()) {
            case SCENE, WHITE_BG -> count(command.getCount());
            case SUIT -> suitCount(command.getSuit());
        };
    }

    /**
     * 商详套图计费张数(商品首图 + 商详套图)
     *
     * @param suit 套图专属参数
     * @return 两类型张数之和, 参数缺失按 0
     */
    private static int suitCount(AiImageSuitSpec suit) {
        return suit == null ? 0 : count(suit.getCoverCount()) + count(suit.getDetailCount());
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