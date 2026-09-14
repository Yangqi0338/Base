package com.newzkl.platform.base.biz.order.model.pallet;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 货盘收货人信息
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PalletShipInfo {
    private String shipName;
    private String shipPhone;
    private String province;
    private String city;
    private String district;
    private String address;
}