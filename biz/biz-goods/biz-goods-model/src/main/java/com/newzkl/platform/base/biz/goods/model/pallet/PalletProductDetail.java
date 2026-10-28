package com.newzkl.platform.base.biz.goods.model.pallet;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 货盘商品详情
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PalletProductDetail {
    /**
     * 商品 ID
     */
    private String productId;
    /**
     * 商品名称
     */
    private String productName;
    /**
     * 商品编码
     */
    private String productCode;
    /**
     * 分类 ID
     */
    private String categoryId;
    /**
     * 分类名称
     */
    private String categoryName;
    /**
     * 品牌 ID
     */
    private String brandId;
    /**
     * 品牌名称
     */
    private String brandName;
    /**
     * 渠道类型
     */
    private String channelType;
    /**
     * 货号
     */
    private String itemCode;
    /**
     * 价格
     */
    private Money price;
    /**
     * 重量
     */
    private BigDecimal weight;
    /**
     * 体积
     */
    private BigDecimal volume;
    /**
     * 库存
     */
    private Integer stock;
    /**
     * 状态
     */
    private Integer state;
    /**
     * 图片地址
     */
    private String imageUrl;
    /**
     * 描述
     */
    private String description;
    /**
     * 扩展信息
     */
    private Map<String, Object> expand;
}
