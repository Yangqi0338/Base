package com.newzkl.platform.base.biz.ai.model.index;

import lombok.Data;
import java.io.Serializable;
import java.util.List;

/**
 * 商品索引 VO（用于向量化存储）
 *
 * @author KC
 */
@Data
public class ProductIndexVO implements Serializable {
    /** SPU ID */
    private Long spuId;
    /** 供应商账号 */
    private Long accountId;
    /** 商品标题 */
    private String title;
    /** 商品描述 */
    private String description;
    /** 商品分类 */
    private String categoryName;
    /** 价格区间 */
    private String priceRange;
    /** 商品参数（规格/材质/尺寸等） */
    private String attributes;
    /** 图片 URL 列表 */
    private List<String> imageUrls;
}