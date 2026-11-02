package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.model.pay.res.RechargeOrderInfo;
import com.newzkl.platform.base.common.ddd.model.constant.FinanceErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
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
 * <p>充值入口职责: 单笔金额上下限校验 (路径金额元, 配置的上下限以 Money 分存储) → 组装
 * {@link OrderPayReq} → 拉起三方支付。上下限取字典 {@code DictEnum.Key.ORDER_CONFIG} 的
 * {@code rechargeMinAmount}/{@code rechargeMaxAmount} (字典单位分, 含边界; 字典缺键时回退默认
 * 100~10000000 分, 即 1~100000 元, 见 {@link OrderConfigVO} 的 {@code rechargeMinAmountOrDefault()}),
 * 与 {@link HuiFuMethod} 的 {@code pay} 拉起前的复核共用同一份配置。</p>
 *
 * @author KC
 */
@RestController
@RequestMapping("payOrder")
@RequiredArgsConstructor
@FuncPermission("支付订单")
public class PayOrderController {

    /**
     * 渠道商充值用途文案
     */
    private static final String CHANNEL_RECHARGE_GOODS_INFO = "采购金";

    private final CashPayService cashPayService;
    private final AccountPurseConfigDomain accountPurseConfigDomain;
    private final DictApi dictApi;

    /**
     * 渠道商充值采购金
     *
     * <p>鉴权说明: 角色校验由入口 (网关 / 鉴权基建) 统一承担。</p>
     *
     * <p>注意: 此处校验的是配置里的 {@code minimumWithdrawalAmount} (最小提现金额) 而非
     * {@code minimumRechargeAmount}, 线上字典只配了提现阈值, 勿擅改此口径。</p>
     *
     * <p>先按字典 {@code ORDER_CONFIG} 的单笔充值上下限校验 (字典分, 缺键回退 100~10000000 分,
     * 即 1~100000 元), 汇付拉起支付前再复核一次</p>
     *
     * @param rechargeAmount 充值金额 (元)
     * @param payType        支付方式 1:微信 2:支付宝 5:微信网页支付
     * @return 汇付支付结果
     */
    @FuncPermission("渠道商充值采购金")
    @PostMapping("/channelRecharge/{amount}/{payType}")
    @ApiPending
    public PlatformResult<HuiFuPayRes> channelRecharge(@PathVariable("amount") BigDecimal rechargeAmount,
                                                  @PathVariable("payType") PaymentEnum.PayType payType) {
        Money money = Money.of(rechargeAmount);
        // 单笔上下限 (先于渠道字典阈值, 与汇付拉起前复核同口径)
        assertRechargeAmountInRange(EarningsEnum.ConsumeType.RECHARGE, money);
        // 渠道商字典最小充值阈值 (旧行为沿用 minimumWithdrawalAmount)
        ChannelConfigVO channelConfig = accountPurseConfigDomain.defaultChannelConfig();
        ThrowsException.isTrue(channelConfig != null && channelConfig.getMinimumWithdrawalAmount() != null
                && channelConfig.getMinimumWithdrawalAmount().greaterThan(money), FinanceErrorCode.LESS_THAN_MINIMUM_RECHARGE_AMOUNT);

        OrderPayReq orderPayReq = buildOrderPayReq(EarningsEnum.ConsumeType.RECHARGE, money, payType);
        RechargeOrderInfo orderInfo = new RechargeOrderInfo();
        orderInfo.setLevel(1);
        orderPayReq.setOrderInfo(JSONUtil.toJsonStr(orderInfo));
        orderPayReq.setGoodsInfo(CHANNEL_RECHARGE_GOODS_INFO);
        return PlatformResult.success(cashPayService.orderPay(orderPayReq));
    }

    /**
     * 供应商充值运营账户
     *
     * <p>按字典 {@code ORDER_CONFIG} 的单笔充值上下限校验 (单位元, 缺键回退 1~100000),
     * 汇付拉起支付前再复核一次。orderInfo 直接存充值金额字符串</p>
     *
     * @param rechargeAmount 充值金额 (元)
     * @param payType        支付方式 1:微信 2:支付宝 5:微信网页支付
     * @return 汇付支付结果
     */
    @FuncPermission("供应商充值运营账户")
    @PostMapping("/supplierRecharge/{rechargeAmount}/{payType}")
    @ApiPending
    public PlatformResult<HuiFuPayRes> supplierRecharge(@PathVariable("rechargeAmount") BigDecimal rechargeAmount,
                                                   @PathVariable("payType") PaymentEnum.PayType payType) {
        Money money = Money.of(rechargeAmount);
        assertRechargeAmountInRange(EarningsEnum.ConsumeType.SUPPLIER_RECHARGE, money);

        OrderPayReq orderPayReq = buildOrderPayReq(EarningsEnum.ConsumeType.SUPPLIER_RECHARGE, money, payType);
        orderPayReq.setOrderInfo(rechargeAmount.toPlainString());
        orderPayReq.setGoodsInfo(EarningsEnum.ConsumeType.SUPPLIER_RECHARGE.getValue());
        return PlatformResult.success(cashPayService.orderPay(orderPayReq));
    }

    /**
     * 充值区块链账户
     *
     * <p>通用充值入口, 不做角色专属阈值: 按字典 {@code ORDER_CONFIG} 的单笔充值上下限校验
     * (单位元, 缺键回退 1~100000), 汇付拉起支付前再复核一次。回调后入钱包
     * {@code BLOCK_CHAIN} 科目。orderInfo 直接存充值金额字符串</p>
     *
     * @param rechargeAmount 充值金额 (元)
     * @param payType        支付方式 1:微信 2:支付宝 5:微信网页支付
     * @return 汇付支付结果
     */
    @FuncPermission("充值区块链账户")
    @PostMapping("/blockChainRecharge/{rechargeAmount}/{payType}")
    @ApiPending
    public PlatformResult<HuiFuPayRes> blockChainRecharge(@PathVariable("rechargeAmount") BigDecimal rechargeAmount,
                                                   @PathVariable("payType") PaymentEnum.PayType payType) {
        Money money = Money.of(rechargeAmount);
        assertRechargeAmountInRange(EarningsEnum.ConsumeType.BLOCK_CHAIN_RECHARGE, money);

        OrderPayReq orderPayReq = buildOrderPayReq(EarningsEnum.ConsumeType.BLOCK_CHAIN_RECHARGE, money, payType);
        orderPayReq.setOrderInfo(rechargeAmount.toPlainString());
        orderPayReq.setGoodsInfo(EarningsEnum.ConsumeType.BLOCK_CHAIN_RECHARGE.getValue());
        return PlatformResult.success(cashPayService.orderPay(orderPayReq));
    }

    /**
     * 按字典订单配置校验充值单笔上下限
     *
     * <p>字典读不到时 {@link DictApi#queryOrderConfig()} 已回填默认值 (100 / 10000000 分,
     * 即 1 / 100000 元), 因此这里不需要再兜空; 校验口径与 {@link HuiFuMethod#pay} 拉起前复核一致</p>
     *
     * @param consumeType 充值消费类型
     * @param money       充值金额
     * @throws BusinessException 越界抛 RECHARGE_AMOUNT_OUT_OF_RANGE
     */
    private void assertRechargeAmountInRange(EarningsEnum.ConsumeType consumeType, Money money) {
        OrderConfigVO orderConfig = dictApi.queryOrderConfig();
        HuiFuMethod.assertRechargeAmountInRange(consumeType, money,
                orderConfig.getRechargeMinAmount(), orderConfig.getRechargeMaxAmount());
    }

    /**
     * 组装充值类支付入参公共字段
     *
     * @param consumeType 支付用途
     * @param money       充值金额 (订单金额=实付金额)
     * @param payType     支付方式
     * @return 支付入参
     */
    private OrderPayReq buildOrderPayReq(EarningsEnum.ConsumeType consumeType, Money money, PaymentEnum.PayType payType) {
        OrderPayReq orderPayReq = new OrderPayReq();
        orderPayReq.setOrderNo(String.valueOf(SnowflakeGenerator.getSnowflakeId()));
        orderPayReq.setConsumeType(consumeType);
        orderPayReq.setOrderAmount(money);
        orderPayReq.setPayAmount(money);
        orderPayReq.setAccountId(SecurityUtils.getAccountId());
        orderPayReq.setAccountName(SecurityUtils.getUsername());
        orderPayReq.setIdentity(SecurityUtils.getIdentity());
        orderPayReq.setPayType(payType);
        return orderPayReq;
    }
}
