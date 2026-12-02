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
 * @author KC
 * 
 * @date
 */
public interface OrderService {

    void receiveSkuOrder(String orderNo, List<String> skuOrderNoList);

    void completeSkuOrder(String orderNo, List<String> skuOrderNoList);

    void orderBalancePay(String... orderNo);

    void orderBalancePay(Long... orderId);

    void orderBalancePay(AccountEnum.Identity identity, Long channelId, String... orderNo);

    Long channelRealOrderFreight(OrderCreateCommand orderCreateCommand);

    void orderDirectPay(String orderNo);

    /**
     * 门店客户支付事件: 会员支付成功建立门店绑定, 已有绑定不重复新增
     *
     * @param orderId 订单id
     */
    void storeAccountPay(Long orderId);

    void deliverCreate(DeliverCommand deliverCommand);

    void fullDeliver(List<FullDeliverExcelVO> lst);

    void splitDeliver(List<SplitDeliverExcelVO> lst);

    /**
     * 超时关闭订单
     */
    void closeOrder(String orderNo);

    /**
     * 微信发货信息上报（整单发货 / 改物流触发）
     *
     * @param orderNo 订单号
     * @param resend 是否为改物流重发
     */
    void wxShippingUpload(String orderNo, boolean resend);

    /**
     * 三方回调关闭订单
     *
     * @param orderNo 交易单号
     * @return true=已关闭或幂等, false=不可关闭
     */
    boolean thirdPartyCloseOrder(String orderNo);

    List<OrderStateCountVO> countOrderState(OrderQuery orderQuery);
}
