package com.newzkl.platform.base.biz.ai.model.image;

import java.util.List;

/**
 * 生图绘制指令
 *
 * <p>领域按场景装配出的供应商无关指令, 由供应商通道翻译为具体协议;
 * 各类型张数决定按张计费的合计</p>
 *
 * @param modelId         使用的模型 ID
 * @param scene           场景卡片
 * @param imageUrls       商品图地址列表
 * @param itemTitle       商品名称(套图使用)
 * @param itemDescription 商品描述/提示词
 * @param count           出图张数(场景图使用)
 * @param suit            套图专属参数(套图使用)
 * @param ratio           生成图比例
 * @param resolution      生成图分辨率
 */
public record AiImageDrawCommand(
        Long modelId,
        AiImageScene scene,
        List<String> imageUrls,
        String itemTitle,
        String itemDescription,
        Integer count,
        AiImageSuitSpec suit,
        String ratio,
        String resolution) {
}
