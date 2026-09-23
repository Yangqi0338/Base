package com.newzkl.platform.base.biz.ai.model.enums;

/**
 * AI 生图场景卡片
 *
 * <p>供应商生图入口的场景样式, 商品套图一次任务自动拆出主图与详情图组合产出</p>
 *
 * @author Reach
 */
public enum AiImageScene {

    /** 白底主图 */
    WHITE_BG("白底主图"),
    /** 场景图 */
    SCENE("场景图"),
    /** 商品套图 */
    SUIT("商品套图");

    private final String value;

    AiImageScene(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
