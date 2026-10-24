package com.newzkl.platform.base.biz.order.model.vo;

import cn.hutool.core.util.DesensitizedUtil;

import com.newzkl.platform.base.common.core.utils.common.PatternUtil;
import lombok.Data;

import java.util.List;

/**
 * 交易单聚合(替 SpuOrderAggVO, SpuOrder 层折叠后)
 * @author KC
 */
@Data
public class OrderRes extends OrderVO {

    /**
     * sku 订单
     */
    private List<SkuOrderVO> skuOrderList;

    /**
     * 收货信息脱敏
     */
    public void doDesensitized() {
        String phone = DesensitizedUtil.mobilePhone(this.getShipPhone());
        this.setShipPhone(phone);
        this.setChannelName(PatternUtil.desensitized(this.getChannelName(), 3, 2));
    }


    public Integer getSkuCount(){

    }
}
