package com.newzkl.platform.base.biz.goods.rpc.model.order;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author niu
 * @description:
 * @date
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderSkuVO implements Serializable {

    /**
     * 本地 SPU ID
     */
    private Long localSpuId;

    /**
     * 三方商品 ID
     */
    private String outSpuId;

    /**
     * 本地 ID
     */
    private Long localId;

    /**
     * 外部 ID
     */
    private String outId;

    /**
     * 购买数量
     */
    private Integer count;

    /**
     * 供应商ID  1 亚运通 2 会订货
     */
    private Long supplierId;
}
