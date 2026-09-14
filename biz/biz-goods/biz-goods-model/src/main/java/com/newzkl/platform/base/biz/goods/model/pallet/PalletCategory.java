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
    private String categoryId;
    private String categoryName;
    private String parentId;
    private Integer level;
    private Integer sort;
    private Integer state;
}