package com.newzkl.platform.base.biz.store.model.store.entity;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreStyleEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.Data;

import jakarta.validation.constraints.NotNull;

/**
 * 门店样式领域对象
 */
@Data
public class StoreStyle extends BaseDTO {
    /**
     * 样式code
     */
    private String styleCode;
    
    /**
     * 样式名称
     */
    private String styleName;
    
    /**
     * 主色
     */
    private String essentialColour;
    
    /**
     * 辅色
     */
    private String auxiliaryColor;
    
    /**
     * 描述
     */
    private String packageDescribe;
    
    /**
     * 类型：1 默认
     */
    private Integer type;

    /**
     * 是否为样板店样式
     */
    private CommonEnum.YesOrNo isModelShop;
    
    /**
     * 状态
     *
     * <p>与 plugin-rule-template 侧 StoreStyleDO/StoreStyleDTO 保持同一枚举，
     * 禁用 YesOrNo：State 含 DEFAULT(-1)/ACTIVE(2)，YesOrNo 无法表达，
     * 且按名拷贝时 valueOf("ENABLE") 会抛 IllegalArgumentException</p>
     */
    private StoreStyleEnum.State state;

    /**
     * 页面类型：HOME_PAGE首页
     */
    @NotNull
    private StoreStyleEnum.PageType pageType;

    /**
     * 样式内容
     */
    private String styleContent;

    /**
     * 商品id集合
     */
    private String goodsIdListStr;

    /**
     * 预览图
     */
    private String previewImage;

}