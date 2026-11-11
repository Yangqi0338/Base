package com.newzkl.platform.base.biz.goods.rpc.model.spu;

import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;

import java.util.List;

/**
* sku
* @author fang
*/
@Data
public class SkuQuery extends BizPageQuery {

    /**
     * spuId集合 (查询)
     */
    private List<Long> spuIdList;

    /**
     * 外部SKU标识集合 (查询)
     */
    private List<String> outSkuIdList;

    /**
     * 外部商品编码 (精确查询)
     */
    private String itemCode;

    public void setSpuId(Long spuId) {
        this.spuIdList = doWrapperList(spuIdList, spuId);
    }
}
