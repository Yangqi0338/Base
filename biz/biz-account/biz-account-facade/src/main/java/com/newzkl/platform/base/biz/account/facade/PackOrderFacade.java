package com.newzkl.platform.base.biz.account.facade;

import com.newzkl.platform.base.biz.account.facade.model.PackOrderFacadeDTO;
import com.newzkl.platform.base.biz.account.facade.model.PackOrderRpcQuery;

/**
 * 入会礼包订单对外契约 (inbound provider)
 *
 * @author KC
 */
public interface PackOrderFacade {

    /**
     * 按订单 ID 查询礼包订单信息
     *
     * @param query 查询条件 (订单 ID)
     * @return 订单信息
     */
    PackOrderFacadeDTO packOrderVO(PackOrderRpcQuery query);

    /**
     * 礼包订单支付成功 (待支付→待发货)
     *
     * @param query 订单入参 (订单 ID)
     */
    void paySuccess(PackOrderRpcQuery query);
}
