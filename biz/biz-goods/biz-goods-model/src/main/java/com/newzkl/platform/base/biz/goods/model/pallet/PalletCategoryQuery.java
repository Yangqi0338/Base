package com.newzkl.platform.base.biz.goods.model.pallet;

import lombok.Data;

/**
 * 货盘分类查询条件
 */
@Data
public class PalletCategoryQuery {

    /**
     * 直接供货平台，hdh 或 le_tai，仅单实现时可省略
     */
    private String platformType;

    /**
     * 是否不分页
     */
    private Boolean nonPaged;

    /**
     * 父分类 ID
     */
    private Long pid;

    /**
     * 分类名称
     */
    private String name;
}
