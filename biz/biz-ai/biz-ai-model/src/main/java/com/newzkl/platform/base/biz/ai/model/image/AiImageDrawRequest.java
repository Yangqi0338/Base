package com.newzkl.platform.base.biz.ai.model.image;

import java.util.List;

/**
 * 生图绘制请求（域内统一入参，由各场景接口适配）
 *
 * <p>场景图与套图参数差异较大, 故对外拆分为两个接口; 进入领域后收敛为本统一结构,
 * 套图专属参数收进 {@link AiImageSuitSpec}, 避免策略接口随场景参数漂移</p>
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
 * @param idempotentKey   幂等键
 */
public record AiImageDrawRequest(
        Long modelId,
        AiImageScene scene,
        List<String> imageUrls,
        String itemTitle,
        String itemDescription,
        Integer count,
        AiImageSuitSpec suit,
        String ratio,
        String resolution,
        String idempotentKey) {
}
