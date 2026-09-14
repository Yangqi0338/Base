package com.newzkl.platform.base.biz.order.model.pallet;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 货盘运费计算商品项
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PalletFreightSkuItem {
    private String outSpuId;
    private String outSkuId;
    private String channelType;
    private String itemCode;
    private Integer num;
}