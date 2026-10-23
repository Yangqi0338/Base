package com.newzkl.platform.base.biz.finance.action.controller;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.model.pay.req.AiTestHuifuPaySuccessReq;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 测试回调控制器
 *
 * <p>仅 dev 环境加载。直接调用既有业务服务模拟三方回调, 不重写回调解析/签名/金额逻辑;
 * 后续其他三方回调按同样方式新增端点和 DTO。</p>
 *
 * @author KC
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/ai-test")
@Profile("dev")
public class AiTestController {

    private final CashPayService cashPayService;

    /**
     * 模拟汇付支付成功
     *
     * @param req 支付单号/汇付流水号/成功金额
     * @return 空结果
     */
    @PostMapping("/huifu/paySuccess")
    public PlatformResult<Void> huifuPaySuccess(@Validated @RequestBody AiTestHuifuPaySuccessReq req) {
        String hfSeqId = StrUtil.isBlank(req.getHfSeqId()) ? "MOCKHF" + req.getTradeNo() : req.getHfSeqId();
        log.info("AI 测试汇付支付成功: tradeNo={}, hfSeqId={}, transAmt={}",
                req.getTradeNo(), hfSeqId, req.getTransAmt());
        cashPayService.alterPayState(req.getTradeNo(), hfSeqId, req.getTransAmt());
        return PlatformResult.success();
    }
}
