package com.newzkl.platform.base.biz.goods.model.pallet;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 货盘品牌
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PalletBrand {
    /**
     * 品牌 ID
     */
    private String brandId;
    /**
     * 品牌名称
     */
    private String brandName;
    /**
     * 品牌编码
     */
    private String brandCode;
    /**
     * 品牌 Logo
     */
    private String logo;
    /**
     * 状态
     */
    private Integer state;
    /** 品牌关联的分类，接收方只保留可见分类。 */
    private java.util.List<Long> categoryIdList;
}
