package com.newzkl.platform.base.biz.order.model.res;

import com.newzkl.platform.base.biz.order.model.vo.OrderVO;
import lombok.Data;

import java.util.List;

/**
 * @author KC
 *  发货完成判断结果
 * @date
 */
@Data
public class DeliverRes {
    /**
     * 发货结果
     */
    private boolean result = true;
    /**
     * 发货完成订单id集合
     */
    private List<Long> completeOrderIdList;
    /**
     * 发货完成sku订单id集合
     */
    private List<Long> completeSkuOrderIdList;
    private OrderVO orderVO;
}
