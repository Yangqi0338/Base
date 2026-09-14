package com.newzkl.platform.base.biz.order.model.pallet;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 运费计算收货地址信息
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FreightShipAreaInfo {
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
    /**
     * 省份编码
     */
    private Integer provinceCode;
    /**
     * 城市编码
     */
    private Integer cityCode;
    /**
     * 区县编码
     */
    private Integer districtCode;
    private String name;
}