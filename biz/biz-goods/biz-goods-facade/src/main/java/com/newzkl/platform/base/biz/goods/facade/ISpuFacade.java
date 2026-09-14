package com.newzkl.platform.base.biz.goods.facade;

import com.newzkl.platform.base.biz.goods.facade.model.SkuQuery;
import com.newzkl.platform.base.common.ddd.facade.*;

import java.util.List;

/**
 * @author muc_fang
 * @Description: 市场
 * @date 2023/11/214:13
 */
public interface ISpuFacade {
    /**
     * SKU列表
     * @param skuQuery
     * @return
     */
    List<ApiSkuVO> skuVOList(SkuQuery skuQuery);

    List<ApiSpuVO> spu(SpuQuery spuQuery);
}