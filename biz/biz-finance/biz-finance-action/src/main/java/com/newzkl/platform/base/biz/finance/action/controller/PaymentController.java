package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.model.pay.req.PaymentCloseCommand;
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
     * 按原支付单回放支付凭证
     *
     * <p>汇付以 {@code req_seq_id} 为幂等键, 同一支付单号二次调用 jspay 只会返回
     * {@code 20000000 重复交易}, 且无「重取支付 url」接口。故重新支付改为回放首次拉起时
     * 落库的支付凭证: 微信小程序返回 {@code payInfo} 拉起参数, 微信网页/支付宝返回
     * {@code qrCode} 支付链接, 全程不调用三方。</p>
     *
     * <p>原支付单已成功或已关闭、凭证缺失、或已过 {@code cancel_time} 时拒绝,
     * 提示用户重新下单。</p>
     *
     * @param command 原支付单号
     * @return 汇付支付结果 (含 payInfo 或 qrCode)
     */
    @PostMapping("/repay")
    @ApiPending
    public PlatformResult<HuiFuPayRes> repay(@RequestBody @Validated PaymentRepayCommand command) {
        return PlatformResult.success(cashPayService.repay(command.getTradeNo()));
    }

    /**
     * 主动关闭支付单
     *
     * <p>仅待支付支付单可关闭; 先调汇付扫码关单, 原交易已成功则拒绝。
     * 关单成功、查无交易或原交易失败才落本地关闭; 已关闭幂等返回。</p>
     *
     * @param command 支付单号
     * @return 空结果
     */
    @PostMapping("/close")
    @ApiPending
    public PlatformResult<Void> close(@RequestBody @Validated PaymentCloseCommand command) {
        cashPayService.closePayment(command.getTradeNo());
        return PlatformResult.success();
    }
}
