package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.application.purse.service.PurseService;
import com.newzkl.platform.base.biz.finance.application.purse.service.XpayRechargeService;
import com.newzkl.platform.base.biz.finance.domain.service.XpayRechargeDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.MemberPurseRechargeReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.VirtualRechargeOrderReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.VirtualGoodsRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.VirtualPayParamsRes;
import com.newzkl.platform.base.biz.finance.model.xpay.XpayDeliverNotifyDTO;
import com.newzkl.platform.base.biz.finance.model.xpay.XpayDeliverVerifyRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 微信虚拟支付充值编排实现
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
     * 通用充值编排 (bizNo 五元组幂等)
     */
    private final PurseService purseService;

    /**
     * {@inheritDoc}
     */
    @Override
    public List<VirtualGoodsRes> goods() {
        return xpayRechargeDomain.goods();
    }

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

        // 走通用充值链路入账: 科目固定余额, 幂等键沿用下单 bizNo
        MemberPurseRechargeReq recharge = new MemberPurseRechargeReq();
        recharge.setTargetAccountId(verify.getAccountId());
        recharge.setPurseType(PurseEnum.Type.BALANCE);
        recharge.setAmount(Money.of(verify.getAmountFen()));
        recharge.setBizNo(verify.getBizNo());
        recharge.setRemark("微信虚拟支付充值 " + verify.getOutTradeNo());
        try {
            purseService.platformRecharge(recharge);
        } catch (Exception e) {
            log.error("虚拟支付充值入账失败 outTradeNo={}", verify.getOutTradeNo(), e);
            throw new PlatformException(BaseErrorCode.CUSTOM, "充值入账失败");
        }
        xpayRechargeDomain.markCredited(verify.getOutTradeNo());
    }
}
