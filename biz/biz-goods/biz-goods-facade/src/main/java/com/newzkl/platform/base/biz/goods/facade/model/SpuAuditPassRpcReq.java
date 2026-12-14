package com.newzkl.platform.base.biz.goods.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/**
 * SPU 审核通过入参
 *
 * @author KC
 */
@Data
public class SpuAuditPassRpcReq implements Serializable {

    /**
     * SPU ID
     */
    private Long spuId;

    /**
     * 平台销售价（分），仅平台入口使用
     */
    private Long platformSalePrice;

    /**
     * SKU 销售价调整，仅渠道入口使用
     */
    private Map<Long, String> skuSalePriceMap;
}
