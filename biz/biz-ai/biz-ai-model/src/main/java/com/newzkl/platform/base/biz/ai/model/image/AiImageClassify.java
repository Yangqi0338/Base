package com.newzkl.platform.base.biz.ai.model.image;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 商品类目
 *
 * <p>供应商按类目匹配背景风格; 编码为绘蛙接口约定值, 供白底图生成请求 classifyId 与场景配置 supportedCategories 白名单共用</p>
 */
@Getter
@AllArgsConstructor
public enum AiImageClassify {

    /** 其他 */
    OTHER(1000, "其他"),
    /** 服饰 */
    CLOTHING(2000, "服饰"),
    /** 箱包 */
    BAG(3000, "箱包"),
    /** 鞋品 */
    SHOES(4000, "鞋品"),
    /** 婴童用品 */
    BABY(5000, "婴童用品"),
    /** 宠物 */
    PET(6000, "宠物"),
    /** 家居用品 */
    HOME(7000, "家居用品"),
    /** 美妆 */
    BEAUTY(8000, "美妆"),
    /** 3C数码 */
    DIGITAL(9000, "3C数码"),
    /** 电器 */
    APPLIANCE(10000, "电器"),
    /** 家具灯饰 */
    FURNITURE_LIGHTING(11000, "家具灯饰"),
    /** 食品厨具 */
    FOOD_KITCHEN(12000, "食品厨具"),
    /** 珠宝饰品 */
    JEWELRY(13000, "珠宝饰品"),
    /** 工业和农业 */
    INDUSTRY_AGRICULTURE(14000, "工业和农业"),
    ;

    /**
     * 供应商类目编码
     */
    @JsonValue
    private final Integer code;

    /**
     * 类目展示名
     */
    private final String value;
}