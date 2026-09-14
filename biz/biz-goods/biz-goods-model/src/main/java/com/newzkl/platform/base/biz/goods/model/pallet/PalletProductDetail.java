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
    private String productId;
    private String productName;
    private String productCode;
    private String categoryId;
    private String categoryName;
    private String brandId;
    private String brandName;
    private String channelType;
    private String itemCode;
    private Money price;
    private BigDecimal weight;
    private BigDecimal volume;
    private Integer stock;
    private Integer state;
    private String imageUrl;
    private String description;
    private Map<String, Object> expand;
}