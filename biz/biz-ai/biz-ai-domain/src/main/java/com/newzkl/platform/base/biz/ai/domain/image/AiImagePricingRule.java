package com.newzkl.platform.base.biz.ai.domain.image;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.image.AiImageDrawCommand;
import com.newzkl.platform.base.biz.ai.model.image.AiImagePrice;

/**
 * 生图按张计费规则
 *
 * <p>先按场景解析出价格档位, 再以该档单张价 × 出图张数合计;
 * 合计与计费张数同源, 保证日志、对账与扣费口径一致;
 * 白底图恒 1 张、主图套图与详情页套图恒 5 张, 均在场景策略装配 len</p>
 */
public final class AiImagePricingRule {

    private AiImagePricingRule() {
    }

    /**
     * 按场景与参数解析价格档位
     *
     * <p>场景图、白底图、商品主图套图、商品详情页套图与图片设计各一档</p>
     *
     * @param command 绘制指令
     * @return 价格档位编码
     */
    public static AiEnum.MediaPriceCode priceCode(AiImageDrawCommand command) {
        return switch (command.getScene()) {
            case SCENE -> AiEnum.MediaPriceCode.SCENE;
            case WHITE_BG -> AiEnum.MediaPriceCode.WHITE_BG;
            case MAIN_IMAGE_SET -> AiEnum.MediaPriceCode.MAIN_IMAGE_SET;
            case DETAIL_PAGE_SET -> AiEnum.MediaPriceCode.DETAIL_PAGE_SET;
            case IMAGE_DESIGN -> AiEnum.MediaPriceCode.IMAGE_DESIGN;
            case VIDEO_GENERATE -> throw new IllegalStateException("生图链路不支持视频场景");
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
     * <p>取绘制指令的套图张数 len: 场景图为请求张数快照, 其余场景由策略按供应商固定张数装配;
     * 详情页套图的拼合长图不计费</p>
     *
     * @param command 绘制指令
     * @return 该任务实际产出并计费的图片张数
     */
    public static int quantity(AiImageDrawCommand command) {
        return command.getLen() != null && command.getLen() > 0 ? command.getLen() : 0;
    }
}
