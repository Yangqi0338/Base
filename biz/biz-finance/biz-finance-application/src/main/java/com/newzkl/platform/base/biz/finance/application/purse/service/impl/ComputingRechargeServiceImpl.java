package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import com.newzkl.platform.base.biz.finance.application.purse.service.ComputingRechargeService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 算力充值应用服务实现
 *
 * <p>事务上移 application 理由: 营销金兑换为跨科目编排 (落支付单 + 扣营销金 + 加算力 +
 * 支付单置成功), 需单事务保证要么全成要么全回滚, 单一 domain 服务无法覆盖;
 * 三方支付分支无动账, 事务内仅落支付单</p>
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class ComputingRechargeServiceImpl implements ComputingRechargeService {

    private final AccountPurseDomain accountPurseDomain;
    private final AccountPurseConfigDomain accountPurseConfigDomain;
    private final PaymentDomain paymentDomain;
    private final DictApi dictApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderPayReq supplierComputingRecharge(Money rechargeAmount, PaymentEnum.PayType payType) {
        // 单笔上下限: ORDER_CONFIG 字典 (缺键回退 1~100000 元), 与 supplierRecharge 同口径
        OrderConfigVO orderConfig = dictApi.queryOrderConfig();
        HuiFuMethod.assertRechargeAmountInRange(EarningsEnum.ConsumeType.COMPUTING_RECHARGE, rechargeAmount,
                orderConfig.getRechargeMinAmount(), orderConfig.getRechargeMaxAmount());

        OrderPayReq orderPayReq = buildOrderPayReq(rechargeAmount, payType);

        if (PaymentEnum.PayType.MARKETING == payType) {
            // 供应商营销金即时结算: 先落支付单拿 tradeNo 作关联键, 同一事务内读一次比例换算后扣金加算力
            String tradeNo = paymentDomain.saveOrderPayRecord(orderPayReq, null);
            long computing = accountPurseConfigDomain.convertToComputing(rechargeAmount);
            // 营销金扣款流水保留「充值x元，到账y算力」; 算力入账流水按「关联单号/充值金额/备注」结构
            accountPurseDomain.subAmount(buildRecordReq(PurseEnum.Type.MARKETING, rechargeAmount, tradeNo,
                    ComputingRechargeService.rechargeRemark(rechargeAmount, computing)));
            accountPurseDomain.addAmount(buildRecordReq(PurseEnum.Type.COMPUTING, Money.of(computing), tradeNo,
                    ComputingRechargeService.alterRemark(tradeNo, rechargeAmount,
                            ComputingRechargeService.payRemark(PaymentEnum.PayType.MARKETING))));
            // 余额即时支付无三方回调: 支付单直接置成功, 避免残留「待支付」单
            if (!paymentDomain.alterPayState(tradeNo, null)) {
                throw new PlatformException(BaseErrorCode.SERVER, "支付单状态更新失败");
            }
            return null;
        }
        return orderPayReq;
    }

    /**
     * 组装算力充值支付入参 (订单金额=实付金额, 均为元金额; orderInfo 存充值金额字符串)
     *
     * @param rechargeAmount 充值金额 (元)
     * @param payType        支付方式
     * @return 支付入参
     */
    private OrderPayReq buildOrderPayReq(Money rechargeAmount, PaymentEnum.PayType payType) {
        OrderPayReq req = new OrderPayReq();
        req.setOrderNo(String.valueOf(SnowflakeGenerator.getSnowflakeId()));
        req.setConsumeType(EarningsEnum.ConsumeType.COMPUTING_RECHARGE);
        req.setOrderAmount(rechargeAmount);
        req.setPayAmount(rechargeAmount);
        req.setOrderInfo(rechargeAmount.toJSONString());
        req.setGoodsInfo(EarningsEnum.ConsumeType.COMPUTING_RECHARGE.getValue());
        req.setAccountId(SecurityUtils.getAccountId());
        req.setAccountName(SecurityUtils.getUsername());
        req.setPayType(payType);
        // 下单身份落支付单: 三方回调动账按身份校验, 缺失回调动账会拒执
        req.setIdentity(SecurityUtils.getIdentity());
        return req;
    }

    /**
     * 组装账户变动记录请求 (动账 + 记录一体)
     *
     * @param purseType 动账科目 (营销金扣款为 MARKETING, 算力入账为 COMPUTING)
     * @param amount    变动额度 (营销金行为元金额, 算力行为算力整值)
     * @param tradeNo   支付单号 (两条流水共用同一关联键)
     * @param remark    动账备注
     * @return 变动记录请求
     */
    private AccountPurseAlterRecordReq buildRecordReq(PurseEnum.Type purseType, Money amount,
                                                      String tradeNo, String remark) {
        AccountPurseAlterRecordReq req = new AccountPurseAlterRecordReq();
        req.setAccountId(SecurityUtils.getAccountId());
        req.setAccountType(PurseEnum.User.SUPPLIER);
        req.setPurseType(purseType);
        req.setAmount(amount);
        req.setAlterType(PurseEnum.AlterType.COMPUTING_RECHARGE);
        req.setJoinRecordKey(tradeNo);
        req.setRemark(remark);
        return req;
    }
}
