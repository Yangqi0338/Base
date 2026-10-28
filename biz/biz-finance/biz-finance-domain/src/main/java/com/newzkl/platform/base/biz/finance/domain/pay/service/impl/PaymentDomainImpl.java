package com.newzkl.platform.base.biz.finance.domain.pay.service.impl;


import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.OrderPayRepository;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.model.assembler.PaymentAssembler;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.biz.finance.model.pay.req.PaymentQuery;
import com.newzkl.platform.base.biz.finance.model.pay.res.TradeOrderInfoRes;
import com.newzkl.platform.base.biz.finance.model.pay.vo.OrderPayeeInfoVO;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author niu
 * @description: 订单支付接口实现
 * @date 2023/12/19 17:01
 */
@Service
@RequiredArgsConstructor
public class PaymentDomainImpl implements PaymentDomain {

    private final OrderPayRepository orderPayRepository;
    private final PaymentAssembler assembler;

    @Override
    public String saveOrderPayRecord(OrderPayReq req, List<OrderPayeeInfoVO> orderPayeeInfos) {
        PaymentVO paymentVO = assembler.req2VO(req);
        if (!JSONUtil.isTypeJSON(paymentVO.getOrderInfo())) {
            JSONObject jsonObj = new JSONObject();
            jsonObj.set("value", paymentVO.getOrderInfo());
            paymentVO.setOrderInfo(JSONUtil.toJsonStr(jsonObj));
        }
        return orderPayRepository.saveOrderPayRecord(paymentVO, orderPayeeInfos);
    }

    @Override
    public boolean alterPayState(String tradeNo, String tripartiteTradeNo) {
        return orderPayRepository.alterPayState(tradeNo, tripartiteTradeNo);
    }

    @Override
    public void resetTripartiteTradeNo(String tradeNo, String tripartiteTradeNo) {
        orderPayRepository.resetTripartiteTradeNo(tradeNo, tripartiteTradeNo);
    }

    @Override
    public void resetPayPending(String tradeNo) {
        orderPayRepository.resetPayPending(tradeNo);
    }

    @Override
    public TradeOrderInfoRes tradeOrderQuery(String tradeNo) {
        return orderPayRepository.tradeOrderQuery(tradeNo);
    }

    @Override
    public TradeOrderInfoRes tradeOrderQueryByOrderNo(String orderNo) {
        return orderPayRepository.tradeOrderQueryByOrderNo(orderNo);
    }

    @Override
    public Page<PaymentVO> tradeOrderQuery(PaymentQuery query) {
        return orderPayRepository.tradeOrderQuery(query);
    }

    @Override
    public List<PaymentVO> listTimeoutPending(LocalDateTime updateTimeBefore, int limit) {
        return orderPayRepository.listTimeoutPending(updateTimeBefore, limit);
    }

    @Override
    public boolean closePending(String tradeNo) {
        return orderPayRepository.closePending(tradeNo);
    }
}
