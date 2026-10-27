package com.newzkl.platform.base.biz.order.model.res;

import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import lombok.Data;

import java.util.List;

/**
 * @author KC
 * 
 * @date
 */
@Data
public class RefundCreateRes {
    private Long refundId;
    /**
     * 申请的sku订单号集合
     */
    private List<String> skuOrderNoList;

    private RefundDTO refund;
}
