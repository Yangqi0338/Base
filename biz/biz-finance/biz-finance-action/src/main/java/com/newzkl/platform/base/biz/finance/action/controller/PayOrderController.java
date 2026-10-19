package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * 支付订单控制器
 *
 * <p>迁移自 new-scm {@code com.zkl.scm.finance.interfaces.pay.PayOrderController}。
 * 旧实现经 {@code IOrderPayApi} Dubbo 调用, 新实现直接编排 {@code CashPayService};
 * 旧出参 {@code PayBaseResult} 收敛为具体的 {@code HuiFuPayRes} (汇付是当前唯一通道)。</p>
 *
 * @author KC
 */
@RestController
@RequestMapping("payOrder")
@RequiredArgsConstructor
@FuncPermission("支付订单")
public class PayOrderController {

    private final CashPayService cashPayService;

    /**
     * 渠道商充值采购金
     *
     * <p>鉴权说明: 旧实现带 {@code @RoleLimit(CHANNEL)}。Base 不迁鉴权注解, 角色校验由入口
     * (网关 / 鉴权基建) 统一承担。</p>
     *
     * <p>注意: 旧实现校验的是配置里的 {@code minimumWithdrawalAmount} (最小提现金额) 而非
     * {@code minimumRechargeAmount}, 此处按旧行为原样迁移, 避免线上字典只配了提现阈值时改变准入。</p>
     *
     * <p>先按 {@code FinanceProperties} 单笔充值上下限校验, 汇付拉起支付前再复核一次</p>
     *
     * @param rechargeAmount    充值金额
     * @param payType 支付方式 1:微信 2:支付宝
     * @return 汇付支付结果
     */
    @FuncPermission("渠道商充值采购金")
    @PostMapping("/channelRecharge/{amount}/{payType}")
    @ApiPending
    public PlatformResult<HuiFuPayRes> channelRecharge(@PathVariable("amount") BigDecimal rechargeAmount,
                                                  @PathVariable("payType") PaymentEnum.PayType payType) {
        Money money = Money.of(rechargeAmount);
        HuiFuPayRes res = cashPayService.recharge(EarningsEnum.ConsumeType.RECHARGE, payType, money);
        return PlatformResult.success(res);
    }



    /**
     * 供应商充值运营账户
     *
     * <p>按 {@code FinanceProperties} 单笔充值上下限校验, 汇付拉起支付前再复核一次</p>
     *
     * @param rechargeAmount 充值金额
     * @param payType        支付方式 1:微信 2:支付宝
     * @return 汇付支付结果
     */
    @FuncPermission("供应商充值运营账户")
    @PostMapping("/supplierRecharge/{rechargeAmount}/{payType}")
    @ApiPending
    public PlatformResult<HuiFuPayRes> supplierRecharge(@PathVariable("rechargeAmount") BigDecimal rechargeAmount,
                                                   @PathVariable("payType") PaymentEnum.PayType payType) {
        Money money = Money.of(rechargeAmount);
        HuiFuPayRes res = cashPayService.recharge(EarningsEnum.ConsumeType.SUPPLIER_RECHARGE, payType, money);
        return PlatformResult.success(res);
    }
}
