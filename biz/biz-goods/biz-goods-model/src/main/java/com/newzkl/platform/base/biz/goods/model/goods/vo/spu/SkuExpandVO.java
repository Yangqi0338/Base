package com.newzkl.platform.base.biz.goods.model.goods.vo.spu;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import lombok.Data;

/**
 * sku
 *
 * @author fang
 */
@Data
public class SkuExpandVO {
    /**
     * 渠道类型
     */
    private String channelType;
    /**
     * 商品编码
     */
    private String itemCode;
    /**
     * 单位
     */
    private String unit;
    /**
     * 外部 SKU 销售状态
     */
    private PalletGoodsEnum.OutState salesStatus;
}