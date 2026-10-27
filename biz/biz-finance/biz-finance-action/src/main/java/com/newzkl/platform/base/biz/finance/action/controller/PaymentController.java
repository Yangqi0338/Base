package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.model.pay.req.PaymentQuery;
import com.newzkl.platform.base.biz.finance.model.pay.req.PaymentRepayCommand;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayRes;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentVO;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 充值记录控制器
 *
 * @author KC
 */
@RestController
@RequestMapping("payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentDomain paymentDomain;
    private final CashPayService cashPayService;

    /**
     * 充值记录查询
     *
     * @param query 查询入参
     * @return 支付记录分页
     */
    @PostMapping("/paymentList")
    @ApiPending
    public PlatformResult<Page<PaymentVO>> paymentList(@RequestBody PaymentQuery query) {
        // 平台侧有两个身份: PLATFORM(1) 管理员 与 EMP(2) 平台员工, 都按平台视角查全量;
        // 只放行 PLATFORM 会把 EMP 的查询按自身 accountId 过滤成 0 条(实测 admin 登录即 EMP)
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        if (AccountEnum.Identity.PLATFORM != identity && AccountEnum.Identity.EMP != identity) {
            query.setAccountId(SecurityUtils.getAccountId());
            query.setIdentity(identity);
        }
        return PlatformResult.success(paymentDomain.tradeOrderQuery(query));
    }

    /**
     * 按支付单重新发起汇付支付
     *
     * <p>沿用原支付单的订单号、消费类型、金额、身份与支付方式, 重新落支付单并拉起汇付;
     * 原支付单已成功、非微信/支付宝或非本人支付单时拒绝。</p>
     *
     * @param command 原支付单号
     * @return 汇付支付结果 (含二维码或拉起参数)
     */
    @PostMapping("/repay")
    @ApiPending
    public PlatformResult<HuiFuPayRes> repay(@RequestBody @Validated PaymentRepayCommand command) {
        return PlatformResult.success(cashPayService.repay(command.getTradeNo()));
    }
}
