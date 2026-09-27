package com.newzkl.platform.base.biz.ai.model.image;

/**
 * 生图各档单张定价
 *
 * <p>按张计费: 场景图一档, 套图的普通图与 A+ 图各一档</p>
 *
 * @param scene 场景图单张定价
 * @param suit  套图非 A+ 图单张定价
 * @param aplus A+ 图单张定价
 */
public record AiImagePricing(
        AiImageUnitPrice scene,
        AiImageUnitPrice suit,
        AiImageUnitPrice aplus) {
}
