package com.newzkl.platform.base.biz.goods.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * SKU 批量库存扣减请求
 *
 * @author KC
 */
@Data
public class SkuStockDeductRpcReq implements Serializable {

    /**
     * 来源订单号（用于事件溯源，可为空）
     */
    private String orderNo;

    /**
     * 扣减明细列表
     */
    private List<SkuStockDeductItem> items;
}
