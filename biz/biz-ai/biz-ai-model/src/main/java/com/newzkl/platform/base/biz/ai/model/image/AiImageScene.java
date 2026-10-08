package com.newzkl.platform.base.biz.ai.model.image;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * AI 生图场景
 *
 * <p>对应供应商工作台的场景卡片, 一张商品图按场景产出不同用途的图片物料</p>
 */
@Getter
@AllArgsConstructor
public enum AiImageScene {

    /** 场景图: 商品置于真实/创意场景 */
    SCENE("场景图"),
    /** 商品套图: 一次任务拆出主图+详情图组合 */
    SUIT("商品套图"),
    /** 商品换背景: 白底商品图智能替换背景 */
    WHITE_BG("商品换背景"),
    ;

    /**
     * 场景展示名
     */
    private final String value;
}
