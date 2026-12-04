package com.newzkl.platform.base.biz.order.domain.adapt.api;

import com.newzkl.platform.base.biz.order.model.wx.WxPaidOrder;
import com.newzkl.platform.base.biz.order.model.wx.WxPaidOrderQuery;
import com.newzkl.platform.base.common.core.wechat.WxEnum;
import com.newzkl.platform.base.biz.order.model.wx.WxShippingUploadReq;

import java.util.List;

/**
 * 微信小程序发货信息管理出站端口
 *
 * @author KC
 */
public interface WxShippingApi {

    /**
     * 按 openid + 支付时间窗口 + 订单状态反查微信支付单(自动翻页取全)
     *
     * @param query 反查条件
     * @return 微信支付单列表, 无结果返回空列表
     */
    List<WxPaidOrder> listPaidOrders(WxPaidOrderQuery query);

    /**
     * 发货信息录入
     *
     * <p>网络异常 / 微信系统繁忙(-1)抛异常交上游重试; 业务错误码返回 {@link WxEnum.ShippingResult#MANUAL}</p>
     *
     * @param req 录入请求
     * @return 录入结果
     */
    WxEnum.ShippingResult upload(WxShippingUploadReq req);
}
