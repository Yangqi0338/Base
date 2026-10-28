package com.newzkl.platform.base.biz.goods.model.pallet;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 货盘类目
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PalletCategory {
    /**
     * 分类 ID
     */
    private String categoryId;
    /**
     * 分类名称
     */
    private String categoryName;
    /**
     * 父分类 ID
     */
    private String parentId;
    /**
     * 层级
     */
    private Integer level;
    /**
     * 排序
     */
    private Integer sort;
    /**
     * 状态
     */
    private Integer state;
}
