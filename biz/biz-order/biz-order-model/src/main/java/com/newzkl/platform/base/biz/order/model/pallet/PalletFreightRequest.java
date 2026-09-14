package com.newzkl.platform.base.biz.order.model.pallet;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 货盘运费计算请求
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PalletFreightRequest {
    /**
     * 收货省份
     */
    private String province;
    /**
     * 收货城市
     */
    private String city;
    /**
     * 收货区县
     */
    private String district;
    private String shipName;
    /**
     * 商品列表
     */
    private List<PalletFreightSkuItem> skuList;
}