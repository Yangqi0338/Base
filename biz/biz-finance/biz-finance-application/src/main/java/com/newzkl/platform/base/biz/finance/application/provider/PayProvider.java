package com.newzkl.platform.base.biz.finance.application.provider;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.NumberUtil;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.MessageApi;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.facade.PayFacade;
import com.newzkl.platform.base.biz.finance.facade.model.PaymentRecordRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.PaymentRecordRpcVO;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.HuiFuRefundReq;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayRes;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuRefundRes;
import com.newzkl.platform.base.common.ddd.facade.*;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.biz.finance.model.pay.req.PaymentQuery;
import com.newzkl.platform.base.biz.finance.model.pay.res.GoodsSeatOrderInfo;
import com.newzkl.platform.base.biz.finance.model.pay.res.TradeOrderInfoRes;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentVO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author niu
 * @description: 余额支付api
 * @date 2024/1/22 10:10
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class PayProvider implements PayFacade {

    /**
     * 汇付交易状态: 初始(未终态)
     */
    private static final String TRANS_STAT_INIT = "I";

    private final PaymentDomain paymentDomain;
    private final AccountPurseDomain purseDomain;
    private final AccountPurseConfigDomain purseConfigDomain;
    private final CashPayService cashPayService;
    private final MessageApi messageApi;
    private final AccountApi accountApi;

    /**
     * 拉起三方现金支付
     *
     * <p>外层不加 {@code @Transactional} / {@code @DistributedLock}: 锁与事务边界归内层实现,
     * 外层再套会把「调用汇付」这个外部 IO 圈进事务</p>
     *
     * @param req 支付入参
     * @return 三方支付结果
     */
    @Override
    public PayResult orderPay(OrderPayReq req) {
        HuiFuPayRes payRes = cashPayService.orderPay(req);
        // 收敛成 facade 具体 DTO: 接口出参过 RPC 会退化成默认值, 平台单号与二维码都会丢
        PayResult result = new PayResult();
        result.setTradeNo(payRes.getTradeNo());
        result.setThirdTradeNo(payRes.getTripartiteNo());
        result.setQrCode(payRes.getQrCode());
        result.setPayInfo(payRes.getPayInfo());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BalancePayResult balancePay(BalancePayReq req) {
        ThrowsException.isTrue(req.getPurseType() == null, BaseErrorCode.PARAM, "扣款科目不能为空");
        // 定义接口返回对象，返回支付状态
        BalancePayResult balancePayResult = new BalancePayResult();
        // 扣减账户余额 支付金额+服务费
        Money subTotalAmount = req.getPayAmount();
        AccountPurseAlterRecordReq subRecordReq = TransferUtils.transfer(req,AccountPurseAlterRecordReq.class);
        // 扣款科目显式 set: 不把「钱从哪个账户扣」交给反射静默拷贝, 上游改名会退化成 null 且编译零报错
        subRecordReq.setPurseType(req.getPurseType());
        subRecordReq.setAmount(subTotalAmount);
        subRecordReq.setAlterType(PurseEnum.AlterType.ORDER_PAY);
        subRecordReq.setJoinRecordKey(req.getOrderNo());
        try {
            purseDomain.subAmount(subRecordReq);
        }catch (Exception e) {
            balancePayResult.setPayState(false);
        }

        return balancePayResult;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberRefundRes sellAfterRefund(SellAfterRefundReq req) {
        MemberRefundRes refundRes = new MemberRefundRes();
        TradeOrderInfoRes tradeOrderInfoRes = paymentDomain.tradeOrderQueryByOrderNo(req.getOrderNo());
        if (tradeOrderInfoRes != null) {
            // 客户退款 同步即可
            refundRes.setRefundNo(tradeOrderInfoRes.getTradeNo());
            try {
                HuiFuRefundRes huiFuRefundRes = refund(req, tradeOrderInfoRes.getTradeNo(), tradeOrderInfoRes.getPayTime());
                refundRes.setThirdTradeNo(huiFuRefundRes.getTripartiteNo());
                refundRes.setRefundState(resolveThirdRefundState(huiFuRefundRes));
                if (HuifuEnum.HuiFuResState.F == refundRes.getRefundState()) {
                    refundRes.setRefundWarnMsg(huiFuRefundRes.getRespDesc());
                }
            } catch (Exception e) {
                refundRes.setRefundWarnMsg(e.getMessage());
                return refundRes;
            }
        }

        // 渠道商返还: 2026-10-20 签字口径 (A3) = 毛利(销售价−采购价), 服务费不退。
        // marginAmount 为 null 表示调用方未升级(存量链路), 回退旧口径 退款金额+服务费 兼容。
        Money channelRefundAmount = req.getMarginAmount() != null
                ? req.getMarginAmount()
                : req.getRefundAmount().add(req.getServiceAmount());
        if (channelRefundAmount.greaterThanZero()) {
            // 渠道商退款
            AccountPurseAlterRecordReq recordReq = TransferUtils.transfer(req, AccountPurseAlterRecordReq.class);
            recordReq.setAccountType(PurseEnum.User.CHANNEL);
            recordReq.setPurseType(PurseEnum.Type.PURCHASE);
            recordReq.setAmount(channelRefundAmount);
            recordReq.setJoinRecordKey(req.getSellAfterOrderNo());
            recordReq.setAlterType(PurseEnum.AlterType.SELL_AFTER);
            purseDomain.refundAddAmount(recordReq);
        }

        return refundRes;
    }

    /**
     * 售后退款结果查询
     *
     * <p>退款受理为处理中时, 按退款全局流水号查询实际退款结果; 查询同样返回 resp_code 与 trans_stat,
     * 状态解析与退款受理保持一致
     *
     * @param req 查询请求(三方退款单号)
     * @return 退款结果, refundState 为实际退款状态
     */
    @Override
    public MemberRefundRes sellAfterRefundQuery(SellAfterRefundQueryReq req) {
        MemberRefundRes refundRes = new MemberRefundRes();
        HuiFuRefundRes huiFuRefundRes = HuiFuMethod.refundQuery(req.getThirdTradeNo());
        refundRes.setRefundState(resolveThirdRefundState(huiFuRefundRes));
        if (HuifuEnum.HuiFuResState.F == refundRes.getRefundState()) {
            refundRes.setRefundWarnMsg(huiFuRefundRes.getRespDesc());
        }
        return refundRes;
    }

    /**
     * 解析汇付退款交易状态
     *
     * <p>resp_code 为 00000000 时实际结果以 trans_stat 为准; 00000100(交易正在处理中)未终态,
     * 与 trans_stat 的处理中/初始一并返回处理中, 交调用方查询退款结果
     *
     * @param huiFuRefundRes 汇付退款/退款查询返回
     * @return S 成功 / P 处理中 / F 失败
     */
    private static HuifuEnum.HuiFuResState resolveThirdRefundState(HuiFuRefundRes huiFuRefundRes) {
        String transStat = huiFuRefundRes.getTransStat();
        if (HuifuEnum.HuiFuResState.F.name().equals(transStat)) {
            return HuifuEnum.HuiFuResState.F;
        }
        if (HuifuEnum.BizResCode.PROCESSING.getCode().equals(huiFuRefundRes.getRespCode())
                || HuifuEnum.HuiFuResState.P.name().equals(transStat)
                || TRANS_STAT_INIT.equals(transStat)) {
            return HuifuEnum.HuiFuResState.P;
        }
        return HuifuEnum.isSuccess(huiFuRefundRes.getRespCode())
                ? HuifuEnum.HuiFuResState.S : HuifuEnum.HuiFuResState.F;
    }

    public HuiFuRefundRes refund(SellAfterRefundReq req, String tradeNo, LocalDateTime tradeDate) {
        // C端原路退款 场景大多数是审核|定时任务,同步请求即可
        HuiFuRefundReq refundReq = new HuiFuRefundReq();
        refundReq.setSellAfterOrderNo(String.valueOf(req.getSellAfterOrderNo()));
        refundReq.setTradeNo(tradeNo);
        refundReq.setTradeDate(tradeDate);
        refundReq.setRefundAmount(req.getRefundAmount());
        return HuiFuMethod.refund(refundReq);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void channelSettle(ChannelSettleReq req) {
        AccountPurseAlterRecordReq recordReq = TransferUtils.transfer(req, AccountPurseAlterRecordReq.class);
        recordReq.setAccountType(PurseEnum.User.CHANNEL);
        recordReq.setPurseType(PurseEnum.Type.GOODS_INCOME);
        recordReq.setAmount(req.getSettleAmount());
        recordReq.setJoinRecordKey(req.getJoinSettleOrderNo());
        recordReq.setAlterType(PurseEnum.AlterType.CHANNEL_SETTLE);
        purseDomain.addAmount(recordReq);
        // 结算分润入账后发布渠道商分润收益事件(occurredAt 由 infra 打戳; orderId 供明细追溯)
        messageApi.publishChannelIncome(recordReq.getAccountId(), req.getOrderId(), req.getJoinSettleOrderNo(),
                req.getSettleAmount(), req.getOrderType());
    }

    /**
     * 供应商结算
     *
     * <p>现口径: {@code settleAmount × depositSettleSub%} → {@code PROMISE(3)} 保证金,
     * 其余 → {@code SUPPLIER_INCOME(13)} 收益账户。两笔 purseType 均 {@code isTotalRelation() == true},
     * 由 {@code AccountPurseRepositoryImpl} 自动镜像进 {@code TOTAL}(不变式 {@code TOTAL = Σ(totalRelation 科目)}),
     * 故本方法**零显式 TOTAL 操作**
     *
     * @param req 结算请求, 含 settleAmount / joinSettleOrderNo
     * @return 本次划入保证金(PROMISE)的金额, 供结算单回写 depositAmount; 无抽成或反向结算为 {@code Money.ZERO}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Money supplierSettle(SupplierSettleReq req) {
        Money settleAmount = req.getSettleAmount();
        if (settleAmount == null || settleAmount.isZero()) {
            return Money.ZERO;
        }
        AccountPurseAlterRecordReq recordReq = TransferUtils.transfer(req, AccountPurseAlterRecordReq.class);
        // 关键字段全部显式 set: TransferUtils 是同名浅拷贝, 不匹配静默丢弃, 不可依赖
        recordReq.setAccountType(PurseEnum.User.SUPPLIER);
        recordReq.setJoinRecordKey(req.getJoinSettleOrderNo());
        // 反向结算 (已结算后退款冲正): 负数结算额, 从收益账户扣回, 允许透支为负 (负余额即欠款台账,
        // 后续正向结算自动抵扣); 保证金不在自动流程扣减, 仅作人工兜底。
        if (settleAmount.smallerThanZero()) {
            recordReq.setPurseType(PurseEnum.Type.SUPPLIER_INCOME);
            recordReq.setAmount(Money.ZERO.subtract(settleAmount));
            recordReq.setAlterType(PurseEnum.AlterType.SUPPLIER_SETTLE_DEDUCT);
            purseDomain.subAmount(recordReq);
            log.info("供应商反向结算扣款 accountId={} amount={} settleRecord={}",
                    req.getAccountId(), settleAmount, req.getJoinSettleOrderNo());
            return Money.ZERO;
        }
        Money supplierDeposit = Money.ZERO;
        ConfigSupplierVO supplierConfigVO = purseConfigDomain.querySupplierConfig();
        recordReq.setAlterType(PurseEnum.AlterType.SUPPLIER_SETTLE);
        if (supplierConfigVO.getDepositSettleSub() > 0) {
            // 按全局比例抽一部分结算款补充保证金账户
            supplierDeposit = req.getSettleAmount().multiply(supplierConfigVO.getDepositSettleSub())
                    .divide(Money.HUNDRED);
            recordReq.setPurseType(PurseEnum.Type.PROMISE);
            recordReq.setAmount(supplierDeposit);
            purseDomain.addAmount(recordReq);
        }
        // 其余进收益账户, 可提现
        recordReq.setPurseType(PurseEnum.Type.SUPPLIER_INCOME);
        recordReq.setAmount(req.getSettleAmount().subtract(supplierDeposit));
        purseDomain.addAmount(recordReq);
        return supplierDeposit;
    }


    @Override
    public Page<PaymentRecordRpcVO> queryPaymentRecordPage(PaymentRecordRpcQuery query) {
        ThrowsException.isTrue(query == null || (query.getConsumeType() != EarningsEnum.ConsumeType.RECHARGE
                        && query.getConsumeType() != EarningsEnum.ConsumeType.GOODS_SEAT),
                BaseErrorCode.PARAM, "MMT 支付记录仅支持采购金充值与商品席位购买");
        PaymentQuery paymentQuery = new PaymentQuery();
        paymentQuery.setConsumeType(query.getConsumeType());
        if (query.getOrderNo() != null && !query.getOrderNo().isBlank()) {
            paymentQuery.setOrderNo(query.getOrderNo());
        }
        paymentQuery.setPayState(query.getPayState());
        paymentQuery.setPayTimeStart(query.getPayTimeStart());
        paymentQuery.setPayTimeEnd(query.getPayTimeEnd());
        paymentQuery.reset();
        if (query.getPageNo() != null && query.getPageNo() > 0) {
            paymentQuery.setPageNo(query.getPageNo());
        }
        if (query.getPageSize() != null && query.getPageSize() > 0) {
            paymentQuery.setPageSize(query.getPageSize());
        }
        Page<PaymentVO> page = paymentDomain.tradeOrderQuery(paymentQuery);
        Map<Long, String> accountHeadMap = queryAccountHeadMap(page.getRecords());
        Page<PaymentRecordRpcVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream()
                .map(vo -> toPaymentRecordRpcVO(vo, query.getConsumeType(),
                        accountHeadMap.get(vo.getAccountId())))
                .toList());
        return result;
    }

    private Map<Long, String> queryAccountHeadMap(List<PaymentVO> records) {
        List<Long> accountIds = records.stream()
                .map(PaymentVO::getAccountId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (accountIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> headMap = new HashMap<>();
        try {
            for (AccountGroupVO account : accountApi.accounts(null, accountIds)) {
                headMap.put(account.getId(), account.getHead());
            }
        } catch (Exception e) {
            log.error("支付记录客户头像查询失败, 降级为不带头像, accountIds={}", accountIds, e);
        }
        return headMap;
    }

    private PaymentRecordRpcVO toPaymentRecordRpcVO(PaymentVO source, EarningsEnum.ConsumeType consumeType,
                                                    String accountHead) {
        PaymentRecordRpcVO target = new PaymentRecordRpcVO();
        target.setAccountId(source.getAccountId());
        target.setAccountName(source.getAccountName());
        target.setAccountHead(accountHead);
        target.setOrderNo(source.getOrderNo());
        target.setTradeNo(source.getTradeNo());
        target.setPayAmount(source.getPayAmount());
        target.setPayState(source.getPayState());
        target.setPayTime(source.getPayTime());
        target.setPackageName(resolvePackageName(source.getOrderInfo(), consumeType));
        return target;
    }

    private String resolvePackageName(String orderInfo, EarningsEnum.ConsumeType consumeType) {
        if (consumeType != EarningsEnum.ConsumeType.GOODS_SEAT || orderInfo == null
                || orderInfo.isBlank() || !JSONUtil.isTypeJSON(orderInfo)) {
            return null;
        }
        try {
            GoodsSeatOrderInfo info = JSONUtil.toBean(orderInfo, GoodsSeatOrderInfo.class);
            return info == null ? null : info.getSeatPackageName();
        } catch (Exception e) {
            log.warn("商品席位支付单 orderInfo 解析套餐失败: {}", orderInfo, e);
            return null;
        }
    }

}
