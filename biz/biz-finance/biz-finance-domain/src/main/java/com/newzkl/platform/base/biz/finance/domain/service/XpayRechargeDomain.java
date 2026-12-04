package com.newzkl.platform.base.biz.finance.domain.service;

import com.newzkl.platform.base.biz.finance.model.purse.req.VirtualRechargeOrderReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.VirtualGoodsRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.VirtualPayParamsRes;
import com.newzkl.platform.base.biz.finance.model.xpay.XpayDeliverNotifyDTO;
import com.newzkl.platform.base.biz.finance.model.xpay.XpayDeliverVerifyRes;

import java.util.List;

/**
 * 微信虚拟支付充值领域服务
 *
 * <p>维护充值档位出参、下单支付参数组装与发货通知核验; 充值单为内存态 (重启/发版丢失),
 * 幂等兜底依赖入账流水 bizNo 查重</p>
 *
 * @author noah
 */
public interface XpayRechargeDomain {

    /**
     * 查询可用充值档位
     *
     * <p>来源为配置 {@code platform.fi.xpay.goods}, 金额只信配置</p>
     *
     * @return 档位列表, 未配置时为空列表
     */
    List<VirtualGoodsRes> goods();

    /**
     * 创建虚拟支付充值单并组装 wx.requestVirtualPayment 参数
     *
     * <p>生成独立业务订单号存内存充值单, 换取 session_key 生成用户态签名</p>
     *
     * @param req       商品 ID、wx.login 临时凭证与幂等键
     * @param accountId 充值目标账号 ID (当前登录账号)
     * @return wx.requestVirtualPayment 直传参数
     */
    VirtualPayParamsRes createOrder(VirtualRechargeOrderReq req, Long accountId);

    /**
     * 核验道具发货通知
     *
     * <p>按内存充值单核验商品一致性, 并经服务端 {@code /xpay/query_order} 反查支付状态与实付金额;
     * 重复通知 (已入账) 与非本业务事件静默返回 null, 由调用方直接应答成功</p>
     *
     * @param dto 发货通知报文
     * @return 入账所需订单信息, 静默跳过返回 null
     */
    XpayDeliverVerifyRes verifyDeliver(XpayDeliverNotifyDTO dto);

    /**
     * 标记充值单已入账
     *
     * <p>标记后同单重复通知直接应答成功, 不再重复核验</p>
     *
     * @param outTradeNo 业务订单号
     */
    void markCredited(String outTradeNo);
}
