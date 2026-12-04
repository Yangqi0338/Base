package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.XpayRechargeService;
import com.newzkl.platform.base.biz.finance.domain.service.XpayRechargeDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.VirtualRechargeOrderReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.VirtualPayParamsRes;
import com.newzkl.platform.base.biz.finance.model.xpay.XpayDeliverNotifyDTO;
import com.newzkl.platform.base.biz.finance.model.xpay.XpayDeliverVerifyRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 微信虚拟支付充值编排实现
 *
 * <p>仅支撑小程序虚拟支付上架审核流程: 下单参数组装与发货通知核验, 不做账务入账</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class XpayRechargeServiceImpl implements XpayRechargeService {

    /**
     * 充值领域服务
     */
    private final XpayRechargeDomain xpayRechargeDomain;

    /**
     * {@inheritDoc}
     */
    @Override
    public VirtualPayParamsRes createOrder(VirtualRechargeOrderReq req) {
        return xpayRechargeDomain.createOrder(req, SecurityUtils.getAccountId());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void handleDeliverNotify(String body) {
        ThrowsException.isBlank(body, "发货通知报文为空");
        XpayDeliverNotifyDTO dto;
        try {
            dto = JSONUtil.toBean(body, XpayDeliverNotifyDTO.class);
        } catch (Exception e) {
            log.error("虚拟支付发货通知报文解析失败: {}", body);
            throw new PlatformException(BaseErrorCode.PARAM, "发货通知报文解析失败");
        }

        // 非本业务事件/重复通知返回 null, 静默应答成功
        XpayDeliverVerifyRes verify = xpayRechargeDomain.verifyDeliver(dto);
        if (verify == null) {
            return;
        }
        xpayRechargeDomain.markNotified(verify.getOutTradeNo());
    }
}
