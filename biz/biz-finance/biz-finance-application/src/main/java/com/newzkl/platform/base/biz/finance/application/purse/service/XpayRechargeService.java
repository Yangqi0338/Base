package com.newzkl.platform.base.biz.finance.application.purse.service;

import com.newzkl.platform.base.biz.finance.model.purse.req.VirtualRechargeOrderReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.VirtualGoodsRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.VirtualPayParamsRes;

import java.util.List;

/**
 * 微信虚拟支付充值编排
 *
 * <p>档位/下单/通知核验下沉 {@code XpayRechargeDomain}, 入账统一走
 * {@code PurseService.platformRecharge} 通用充值链路 (bizNo 五元组幂等)</p>
 *
 * @author noah
 */
public interface XpayRechargeService {

    /**
     * 查询可用充值档位
     *
     * @return 档位列表, 未配置时为空列表
     */
    List<VirtualGoodsRes> goods();

    /**
     * 创建虚拟支付充值单
     *
     * <p>充值目标为当前登录账号, 科目固定会员余额 (BALANCE)</p>
     *
     * @param req 商品 ID、wx.login 临时凭证与幂等键
     * @return wx.requestVirtualPayment 直传参数
     */
    VirtualPayParamsRes createOrder(VirtualRechargeOrderReq req);

    /**
     * 处理道具发货通知
     *
     * <p>核验通过后走通用充值链路入账; 非本业务事件/重复通知静默返回;
     * 核验或入账失败抛出 {@code PlatformException}, 由调用方决定微信应答</p>
     *
     * @param body 发货通知报文 (明文 JSON)
     */
    void handleDeliverNotify(String body);
}
