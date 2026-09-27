package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImagePrice;
import com.newzkl.platform.base.biz.ai.model.image.AiImagePricing;
import com.newzkl.platform.base.biz.ai.model.image.AiImageScene;
import com.newzkl.platform.base.biz.ai.model.image.AiImageSuitSpec;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;

/**
 * 生图按张计费规则
 *
 * <p>场景图按出图张数计费; 商品套图按类型拆价: 场景图/卖点图/细节图走普通单价, A+ 图(含手机端)走 A+ 单价。
 * 合计与计费张数同源, 保证日志、对账与扣费口径一致</p>
 */
public final class AiImagePricingRule {

    private AiImagePricingRule() {
    }

    /**
     * 合计任务定价
     *
     * @param command 绘制指令(携带各类型张数)
     * @param pricing 各档单张定价
     * @return 任务定价快照
     */
    public static AiImagePrice quote(AiImageDrawCommand command, AiImagePricing pricing) {
        return switch (command.scene()) {
            case SCENE -> pricing.scene().price().times(count(command.count()));
            case SUIT -> pricing.suit().price().times(normalCount(command))
                    .plus(pricing.aplus().price().times(aplusCount(command)));
            case WHITE_BG -> throw new BusinessException(BaseErrorCode.PARAM,
                    AiImageScene.WHITE_BG.getValue() + "场景暂未开放");
        };
    }

    /**
     * 计费张数
     *
     * @param command 绘制指令
     * @return 该任务实际产出并计费的图片张数
     */
    public static int quantity(AiImageDrawCommand command) {
        return switch (command.scene()) {
            case SCENE -> count(command.count());
            case SUIT -> normalCount(command) + aplusCount(command);
            case WHITE_BG -> 0;
        };
    }

    /**
     * 套图普通图张数(场景图 + 卖点图 + 非白底细节图 + 白底细节图)
     *
     * @param command 绘制指令
     * @return 普通图张数
     */
    private static int normalCount(AiImageDrawCommand command) {
        AiImageSuitSpec suit = command.suit();
        if (suit == null) {
            return 0;
        }
        return count(suit.sceneImgCount())
                + count(suit.sellPointImgCount())
                + count(suit.detailImgNonWhiteBgCount())
                + count(suit.detailImgWhiteBgCount());
    }

    /**
     * 套图 A+ 图张数(普通 A+ + 高级 A+ 电脑端 + 高级 A+ 手机端)
     *
     * <p>手机端张数与电脑端一致, 由开关决定是否生成</p>
     *
     * @param command 绘制指令
     * @return A+ 图张数
     */
    private static int aplusCount(AiImageDrawCommand command) {
        AiImageSuitSpec suit = command.suit();
        if (suit == null) {
            return 0;
        }
        int desktop = count(suit.aplusProNum());
        int mobile = Boolean.TRUE.equals(suit.aplusProGenMobile()) ? desktop : 0;
        return count(suit.aplusNum()) + desktop + mobile;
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
