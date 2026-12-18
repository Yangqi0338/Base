package com.newzkl.platform.base.biz.goods.model.pallet;

import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import lombok.Data;

/**
 * 货盘分类查询条件
 */
@Data
public class PalletCategoryQuery {

    /**
     * 直接供货平台，仅配置一个供货平台时可省略
     */
    private PlatformTypeEnum platformType;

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
