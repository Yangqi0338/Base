package com.newzkl.platform.base.biz.order.model.pallet;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 运费计算命令
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FreightCalcCommand {
    /**
     * 商品ID（SPU）
     */
    private Long spuId;

    /**
     * 运费模板ID
     * <p>特殊值：
     * - 1: 怡亚通货盘
     * - 2: 会订货货盘
     * - 其他: 本地运费模板</p>
     */
    private Long templateId;

    /**
     * 收货地址信息
     */
    private FreightShipAreaInfo shipArea;

    /**
     * 商品运费数据
     */
    private FreightGoodsData goodsData;

    /**
     * 供应商ID
     */
    private Long supplierId;
}