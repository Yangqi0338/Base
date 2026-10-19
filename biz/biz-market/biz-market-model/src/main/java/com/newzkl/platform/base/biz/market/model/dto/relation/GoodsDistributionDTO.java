package com.newzkl.platform.base.biz.market.model.dto.relation;

import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import lombok.Data;

import java.util.List;

/**
 * 经渠道商选品范围校验后的铺货商品
 */
@Data
public class GoodsDistributionDTO {

    /**
     * 渠道商当前选品范围
     */
    private ChannelEnum.PalletScope palletScope;

    /**
     * 商品SPU
     */
    private ApiSpuVO spu;

    /**
     * 商品SKU列表
     */
    private List<ApiSkuVO> skuList;

    /**
     * 本次铺货采用的市场主键
     */
    private Long marketId;
}
