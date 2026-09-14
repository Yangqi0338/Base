package com.newzkl.platform.base.biz.order.model.pallet;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 运费计算商品数据
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FreightGoodsData {
    /**
     * 购买数量
     */
    private Integer num;
    /**
     * 商品重量（kg）
     */
    private BigDecimal weight;
    /**
     * 商品体积（m³）
     */
    private BigDecimal volume;
    /**
     * 外部商品ID（SPU）
     */
    private String outSpuId;
    /**
     * 外部商品ID（SKU）
     */
    private String outSkuId;
    /**
     * 渠道类型
     */
    private String channelType;
    /**
     * 商品编码
     */
    private String itemCode;
    /**
     * 供应商ID
     */
    private Long supplierId;
}