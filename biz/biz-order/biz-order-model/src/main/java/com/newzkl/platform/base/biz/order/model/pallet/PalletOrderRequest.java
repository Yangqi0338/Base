package com.newzkl.platform.base.biz.order.model.pallet;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 货盘订单创建请求
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PalletOrderRequest {
    /**
     * 内部订单号
     */
    private String orderNum;
    /**
     * 收货人信息
     */
    private PalletShipInfo shipInfo;
    /**
     * 商品列表
     */
    private List<PalletOrderSkuItem> skuList;
    /**
     * 备注
     */
    private String remark;
}