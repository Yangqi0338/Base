package com.newzkl.platform.base.biz.order.application.service;


import com.newzkl.platform.base.biz.order.model.req.DeliverCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.vo.FullDeliverExcelVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderStateCountVO;
import com.newzkl.platform.base.biz.order.model.vo.SplitDeliverExcelVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.util.List;

/**
 * @author muc_fang
 * @Description:
 * @date 2024/3/129:44
 */
public interface OrderService {

    void receiveSkuOrder(String orderNo, List<String> skuOrderNoList);

    void completeSkuOrder(String orderNo, List<String> skuOrderNoList);

    void orderBalancePay(AccountEnum.Identity identity, String... orderNo);

    void orderBalancePay1(AccountEnum.Identity identity, Long... orderId);

    void orderBalancePay(AccountEnum.Identity identity, Long channelId, String... orderNo);

    Long channelRealOrderFreight(OrderCreateCommand orderCreateCommand);

    void orderDirectPay(String orderNo);

    void deliverCreate(DeliverCommand deliverCommand);

    void fullDeliver(List<FullDeliverExcelVO> lst);

    void splitDeliver(List<SplitDeliverExcelVO> lst);

    /**
     * 超时关闭订单
     */
    void closeOrder(String orderNo);

    List<OrderStateCountVO> countOrderState(OrderQuery orderQuery);
}
