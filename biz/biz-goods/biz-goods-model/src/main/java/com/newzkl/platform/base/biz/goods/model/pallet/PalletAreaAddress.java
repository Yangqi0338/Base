package com.newzkl.platform.base.biz.goods.model.pallet;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 货盘地区地址
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PalletAreaAddress {
    /**
     * 区域编码
     */
    private String areaCode;
    /**
     * 区域名称
     */
    private String areaName;
    /**
     * 上级区域编码
     */
    private String parentCode;
    /**
     * 层级
     */
    private Integer level;
}
