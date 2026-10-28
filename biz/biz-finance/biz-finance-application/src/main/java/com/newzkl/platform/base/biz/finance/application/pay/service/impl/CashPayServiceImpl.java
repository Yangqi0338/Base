package com.newzkl.platform.base.biz.finance.application.pay.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.*;
import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.HuiFuPayReq;
import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.HuiFuPayStateReq;
import com.newzkl.platform.base.biz.finance.model.pay.res.*;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayRes;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayNotifyRes;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayStateRes;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentVO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.ChannelPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseGoodsSeatReq;
import com.newzkl.platform.base.common.core.model.enums.CacheKey;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.facade.*;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.FinanceErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 现金支付编排实现
 *
 * @author niu
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CashPayServiceImpl implements CashPayService {

    /**
     * 支付单待回调状态过期分钟数
     */
    private static final long PAY_STATE_EXPIRE_MINUTES = 15L;

    /**
     * 支付结果缓存过期分钟数
     */
    private static final long PAY_CACHE_EXPIRE_MINUTES = 60L;

    /**
     * 支付单超时关闭单轮最大条数
     */
    private static final int TIMEOUT_CLOSE_BATCH_SIZE = 200;
    private final PaymentDomain orderPayService;
    private final AccountPurseDomain accountPurseService;
    private final AccountPurseConfigDomain accountPurseConfigDomain;
    private final DictApi dictApi;
    private final GoodsSeatService goodsSeatService;
    private final NotifyApi notifyApi;
    private final CourseApi courseApi;
    private final AccountApi accountApi;
    private final StoreApi storeApi;
    private final PackOrderApi packOrderApi;
    private final OrderApi orderApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void alterPayState(String tradeNo, String thirdOrderNo, String transactionAmount) {
        // 1、更新支付状态,flag表示是否更新成功
        boolean flag = orderPayService.alterPayState(tradeNo, thirdOrderNo);
        if (flag) {
            TradeOrderInfoRes tradeOrder = orderPayService.tradeOrderQuery(tradeNo);

            if (tradeOrder == null) {
                return;
            }
            ThrowsException.isTrue(tradeOrder.getPayAmount() == null || transactionAmount == null
                    || !HuiFuMethod.decorateAmount(tradeOrder.getPayAmount()).equals(transactionAmount), FinanceErrorCode.STATE_ERROR, "汇付回调金额不匹配, tradeNo={}");

            // 支付单业务单号(payment.order_no): GOODS=order 表 order_no, PICK_PACK=pack 订单 id 数字串, 其余类型仅落表
            String orderNo = tradeOrder.getOrderNo();
            Long accountId = tradeOrder.getAccountId();
            EarningsEnum.ConsumeType consumeType = tradeOrder.getConsumeType();
            switch (consumeType) {
                case PICK_PACK:
                    // 礼包无独立业务单号, order_no 存 pack 订单 id
                    Long packOrderId = Long.valueOf(orderNo);
                    log.info("查询订单信息 :" + packOrderId);
                    PackOrderRpcVO packOrderRpcVO = packOrderApi.packOrderVO(packOrderId);
                    // 修正为账号升级判断
                    log.info("账号升级判断: " + accountId + ":" + packOrderRpcVO.getPackLevel());
                    log.info("通知礼包订单:" + packOrderId);
                    packOrderApi.paySuccess(packOrderId);
                    break;
                case RECHARGE:
                    // 2、增加账户余额 + 变动记录修改
                    // 动账账户类型按支付单身份区分渠道商(CHANNEL)/脉脉通渠道商(MMT_CHANNEL); 存量单无身份沿用旧口径 CHANNEL
                    PurseEnum.User purseUser = PurseEnum.User.getByRole(tradeOrder.getIdentity());
                    AccountPurseAlterRecordReq recharge = buildAccountPurseAlterRecord(tradeOrder,
                            purseUser != null ? purseUser : PurseEnum.User.CHANNEL,
                            PurseEnum.Type.PURCHASE,
                            PurseEnum.AlterType.RECHARGE);
                    accountPurseService.addAmount(recharge);
                    // 3、渠道商采购金充值后，更新服务费
                    accountPurseConfigDomain.alterChannelNowChargeConfig(accountId, (int) tradeOrder.getPayAmount().getCent());
                    break;
                case GOODS:
                    // 2、其他消费支付成功后发送mq消息(occurredAt=交易单支付时间, 供 BI 宽表 eventTime 使用);
                    //    channelId=该订单渠道分销来源(Biz-order 支付成功态反查), 供 BI 渠道商订单归属
                    Long orderId = orderApi.orderIdByOrderNo(orderNo);
                    // 订单不存在或已非待付款(超时关闭/取消): 支付单如实保持成功, 但不发支付成功事件, 避免下游扣款/BI 误记
                    if (orderId == null || !orderApi.orderMemberPay(orderId)) {
                        log.error("商品支付成功但订单未流转, 已阻断支付成功事件, 需人工核查退款, tradeNo={}, orderNo={}, orderId={}",
                                tradeNo, orderNo, orderId);
                        break;
                    }
                    Long payOrderChannelId = orderApi.orderChannelId(orderId);
                    notifyApi.orderPaySuccess(orderId, tradeOrder.getPayAmount(),
                            payOrderChannelId, tradeOrder.getPayTime());
                    break;
                case SUPPLIER_RECHARGE:
                    // 2、增加收益余额 + 变动记录修改
                    AccountPurseAlterRecordReq supplierRecharge = buildAccountPurseAlterRecord(tradeOrder,
                            PurseEnum.User.SUPPLIER,
                            PurseEnum.Type.MARKETING,
                            PurseEnum.AlterType.SUPPLIER_OPERATOR_RECHARGE);
                    accountPurseService.addAmount(supplierRecharge);
                    break;
                case DIVIDEND_BONUS:
                    break;
                case GOODS_SEAT:
                    // 回调场景: 三方支付已完成, 只需增加商品位额度
                    SeatPackageOrderInfo seatInfo = JSONUtil.toBean(tradeOrder.getOrderInfo(), SeatPackageOrderInfo.class);
                    if (seatInfo != null && seatInfo.getPurchaseNum() > 0) {
                        goodsSeatService.channelPurchaseGoodsSeat(accountId, seatInfo.getPurchaseNum(),
                                tradeOrder.getPayAmount(), tradeOrder.getPayType(), tradeOrder.getIdentity(),
                                tradeOrder.getTradeNo());
                    }
                    break;
                case STORE:
                    StoreOrderInfo storeOrderInfo = JSONUtil.toBean(tradeOrder.getOrderInfo(), StoreOrderInfo.class);
                    if (storeOrderInfo == null) {
                        return;
                    }
                    String storeName = storeOrderInfo.getStoreName();

                    // 创建渠道商
                    ChannelRegisterReq req = new ChannelRegisterReq();
                    req.setAccountId(accountId);
                    req.setIdentity(storeOrderInfo.getIsChannel() != Boolean.TRUE
                            ? AccountEnum.Identity.MEMBER
                            : AccountEnum.Identity.CHANNEL);
                    req.setStorePermission(CommonEnum.YesOrNo.YES);
                    req.setContactName(storeOrderInfo.getContactName());
                    req.setStoreName(storeName);
                    req.setContactPhone(storeOrderInfo.getContactPhone());

                    accountApi.registerChannel(req);

                    // 创建门店
                    storeApi.openStore(accountId, storeOrderInfo);
                    break;
                case COURSE:
                    // 解析课程订单信息, 写入课程-用户拥有关系
                    CourseOrderInfo courseOrderInfo = JSONUtil.toBean(tradeOrder.getOrderInfo(), CourseOrderInfo.class);
                    if (courseOrderInfo != null && courseOrderInfo.getCourseId() != null) {
                        courseApi.paySuccess(courseOrderInfo.getCourseId(), accountId, courseOrderInfo.getCourseNum(), tradeOrder.getIdentity());
                    }
                    break;
                default:
                    break;
            }

            RedisUtil.set(StrUtil.format(CacheKey.PAYMENT_STATE, consumeType.getCode(), tradeNo),
                    1L, PAY_STATE_EXPIRE_MINUTES, TimeUnit.MINUTES);
        } else {
            logUnmatchedPayCallback(tradeNo, thirdOrderNo);
        }
    }

    /**
     * 记录未命中待支付状态的支付成功回调, 关闭后的迟到回调转人工核查
     *
     * @param tradeNo      支付单号
     * @param thirdOrderNo 三方交易号
     */
    private void logUnmatchedPayCallback(String tradeNo, String thirdOrderNo) {
        TradeOrderInfoRes payment = orderPayService.tradeOrderQuery(tradeNo);
        if (payment == null) {
            log.error("支付成功回调找不到支付单, 需人工核查: tradeNo={}, thirdOrderNo={}", tradeNo, thirdOrderNo);
            return;
        }
        if (PaymentEnum.PayState.CLOSED == payment.getPayState()) {
            log.error("支付单已超时关闭但收到支付成功回调, 需人工核查退款: tradeNo={}, thirdOrderNo={}, orderNo={}, payAmount={}",
                    tradeNo, thirdOrderNo, payment.getOrderNo(), payment.getPayAmount());
            return;
        }
        if (PaymentEnum.PayState.SUCCESS == payment.getPayState()) {
            log.info("支付成功回调重复, 支付单已成功: tradeNo={}, thirdOrderNo={}", tradeNo, thirdOrderNo);
            return;
        }
        log.warn("支付成功回调未命中待支付支付单: tradeNo={}, thirdOrderNo={}, payState={}",
                tradeNo, thirdOrderNo, payment.getPayState());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HuiFuPayRes orderPay(OrderPayReq req) {
        // 1、落库业务支付单; 收款方分账信息暂不启用, 传 null
        String tradeNo = orderPayService.saveOrderPayRecord(req, null);
        // 2、以新支付单号拉起汇付
        return requestHuifuPay(req, tradeNo);
    }

    /**
     * 以指定支付单号拉起汇付, 不新建支付单
     *
     * @param req     支付入参
     * @param tradeNo 平台支付单号
     * @return 汇付支付结果
     */
    private HuiFuPayRes requestHuifuPay(OrderPayReq req, String tradeNo) {
        HuiFuPayRes payRes = HuiFuMethod.pay(buildHuiFuPayReq(req, tradeNo));
        // 回填平台支付单号: 前端取 tradeNo、回调缓存键均依赖该字段
        payRes.setTradeNo(tradeNo);
        // 三方受理成功则回填三方交易号
        if (StrUtil.isNotBlank(payRes.getTripartiteNo())) {
            orderPayService.resetTripartiteTradeNo(tradeNo, payRes.getTripartiteNo());
        }
        // 标记支付单待回调状态, 15 分钟过期
        RedisUtil.set(StrUtil.format(CacheKey.PAYMENT_STATE, req.getConsumeType().getCode(), tradeNo),
                0L, PAY_STATE_EXPIRE_MINUTES, TimeUnit.MINUTES);
        // 缓存三方支付结果
        RedisUtil.set(RedisEnum.Key.ORDER_PAY_CACHE_PRE.getCode(req.getOrderNo()), payRes, PAY_CACHE_EXPIRE_MINUTES, TimeUnit.MINUTES);
        return payRes;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HuiFuPayRes repay(String tradeNo) {
        ThrowsException.isBlank(tradeNo, "支付单号不能为空");
        TradeOrderInfoRes payment = orderPayService.tradeOrderQuery(tradeNo);
        ThrowsException.isNull(payment, BaseErrorCode.PARAM, "支付单不存在");
        assertPaymentOwner(payment);
        ThrowsException.isTrue(PaymentEnum.PayState.SUCCESS == payment.getPayState(),
                FinanceErrorCode.STATE_ERROR.getCode(), "支付单已支付成功, 不能重新发起");
        PaymentEnum.PayType payType = payment.getPayType();
        ThrowsException.isTrue(payType != PaymentEnum.PayType.WX && payType != PaymentEnum.PayType.WX_WEB
                        && payType != PaymentEnum.PayType.ALIPAY,
                BaseErrorCode.PARAM, "仅支持微信/微信网页/支付宝支付单重新发起");
        ThrowsException.isTrue(payment.getPayAmount() == null, BaseErrorCode.PARAM, "支付单金额为空");
        ThrowsException.isTrue(payment.getConsumeType() == null, BaseErrorCode.PARAM, "支付单消费类型为空");
        // 重置为待支付并刷新尝试时间, 避免重发后被超时任务立即关闭
        orderPayService.resetPayPending(tradeNo);

        OrderPayReq req = new OrderPayReq();
        req.setOrderNo(payment.getOrderNo());
        req.setConsumeType(payment.getConsumeType());
        req.setOrderAmount(payment.getGoodsAmount() == null ? payment.getPayAmount() : payment.getGoodsAmount());
        req.setPayAmount(payment.getPayAmount());
        req.setOrderInfo(payment.getOrderInfo());
        req.setGoodsInfo(payment.getConsumeType().getValue());
        req.setAccountId(payment.getAccountId());
        req.setAccountName(payment.getAccountName());
        req.setIdentity(payment.getIdentity());
        req.setPayType(payType);
        // 复用原支付单号, 不新增支付单; 回调仍落原单
        return requestHuifuPay(req, tradeNo);
    }

    @Override
    public int closeTimeoutPayments(int timeoutMinutes) {
        int minutes = Math.max(timeoutMinutes, 1);
        LocalDateTime updateTimeBefore = LocalDateTime.now().minusMinutes(minutes);
        List<PaymentVO> payments = orderPayService.listTimeoutPending(updateTimeBefore, TIMEOUT_CLOSE_BATCH_SIZE);
        int closed = 0;
        for (PaymentVO payment : payments) {
            String tradeNo = payment.getTradeNo();
            try {
                HuiFuPayStateRes payState = queryHuifuPayState(payment);
                if (payState == null) {
                    continue;
                }
                String transStat = payState.getTransStat();
                if (HuiFuMethod.TRANS_STAT_SUCCESS.equals(transStat)) {
                    log.error("支付单超时但汇付已成功, 未关闭, 需人工核查: tradeNo={}, orderNo={}, payAmount={}",
                            tradeNo, payment.getOrderNo(), payment.getPayAmount());
                    continue;
                }
                if (HuiFuMethod.TRANS_STAT_PROCESSING.equals(transStat)) {
                    log.info("支付单汇付处理中, 跳过关闭: tradeNo={}", tradeNo);
                    continue;
                }
                if (!HuiFuMethod.TRANS_STAT_FAIL.equals(transStat) && !HuiFuMethod.TRANS_STAT_INIT.equals(transStat)) {
                    log.warn("支付单汇付状态未知, 跳过关闭: tradeNo={}, transStat={}", tradeNo, transStat);
                    continue;
                }
                if (orderPayService.closePending(tradeNo)) {
                    closed++;
                    log.info("支付单超时关闭: tradeNo={}, orderNo={}, transStat={}", tradeNo, payment.getOrderNo(), transStat);
                }
            } catch (Exception e) {
                log.warn("支付单超时关闭异常, 跳过: tradeNo={}", tradeNo, e);
            }
        }
        return closed;
    }

    /**
     * 查询超时支付单的汇付状态
     *
     * @param payment 支付单
     * @return 汇付状态; 查询失败或缺查询标识返回 null
     */
    private HuiFuPayStateRes queryHuifuPayState(PaymentVO payment) {
        HuiFuPayStateReq req = new HuiFuPayStateReq();
        if (StrUtil.isNotBlank(payment.getTripartiteTradeNo())) {
            req.setHuifuTradeNo(payment.getTripartiteTradeNo());
        } else if (StrUtil.isNotBlank(payment.getTradeNo()) && payment.getUpdateTime() != null) {
            req.setReqSeqId(payment.getTradeNo());
            req.setReqDate(payment.getUpdateTime().format(DateTimeFormatter.BASIC_ISO_DATE));
        } else if (StrUtil.isNotBlank(payment.getTradeNo()) && payment.getCreateTime() != null) {
            req.setReqSeqId(payment.getTradeNo());
            req.setReqDate(payment.getCreateTime().format(DateTimeFormatter.BASIC_ISO_DATE));
        } else {
            log.warn("支付单缺少汇付查询标识, 跳过关闭: tradeNo={}", payment.getTradeNo());
            return null;
        }
        HuiFuPayStateRes res = HuiFuMethod.payState(req);
        if (res == null || !res.isSuccess()) {
            log.warn("支付单汇付查询失败, 跳过关闭: tradeNo={}, respCode={}, respDesc={}", payment.getTradeNo(),
                    res == null ? null : res.getRespCode(), res == null ? null : res.getRespDesc());
            return null;
        }
        return res;
    }

    /**
     * 非平台侧只能重新发起自己的支付单
     *
     * @param payment 原支付单
     */
    private void assertPaymentOwner(TradeOrderInfoRes payment) {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        if (AccountEnum.Identity.PLATFORM == identity || AccountEnum.Identity.EMP == identity) {
            return;
        }
        ThrowsException.isFalse(Objects.equals(payment.getAccountId(), SecurityUtils.getAccountId()), BaseErrorCode.NO_AUTH);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PayBaseResult supplierPurchaseGoodsSeat(SupplierPurchaseGoodsSeatReq req) {
        OrderPayReq orderPayReq = goodsSeatService.supplierPurchaseGoodsSeat(req);
        if (orderPayReq == null) {
            BalancePayResult payBaseResult = new BalancePayResult();
            payBaseResult.setPayState(true);
            return payBaseResult;
        }
        return orderPay(orderPayReq);
    }

    @Override
    public PayBaseResult channelPurchaseGoodsSeat(ChannelPurchaseGoodsSeatReq req) {
        OrderPayReq orderPayReq = goodsSeatService.channelPurchaseGoodsSeat(req);
        if (orderPayReq == null) {
            BalancePayResult payBaseResult = new BalancePayResult();
            payBaseResult.setPayState(true);
            return payBaseResult;
        }
        return orderPay(orderPayReq);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HuiFuPayRes recharge(EarningsEnum.ConsumeType consumeType, PaymentEnum.PayType payType, Money money) {
        // 单笔充值上下限: 字典 ORDER_CONFIG 为准 (缺键回退 1~100000 元), 与 PayOrderController 同口径
        assertRechargeAmountInRange(consumeType, money);
        ChannelConfigVO channelConfig = accountPurseConfigDomain.defaultChannelConfig();
        ThrowsException.isTrue(channelConfig.getMinimumWithdrawalAmount().greaterThan(money), FinanceErrorCode.LESS_THAN_MINIMUM_RECHARGE_AMOUNT);

        OrderPayReq req = buildOrderPayReq(money);
        req.setConsumeType(consumeType);
        req.setPayType(payType);
        // 身份落支付单, 回调动账时区分渠道商(CHANNEL)/脉脉通渠道商(MMT_CHANNEL)
        req.setIdentity(SecurityUtils.getIdentity());

        RechargeOrderInfo orderInfo = new RechargeOrderInfo();
        orderInfo.setLevel(1);
        req.setOrderInfo(JSONUtil.toJsonStr(orderInfo));
        req.setGoodsInfo(consumeType.getValue());
        return orderPay(req);
    }

    /**
     * 按字典订单配置校验充值单笔上下限 (元口径, 含边界)
     *
     * @param consumeType 充值消费类型
     * @param money       充值金额
     * @throws BusinessException 越界抛 RECHARGE_AMOUNT_OUT_OF_RANGE, 文案含当前上下限
     */
    private void assertRechargeAmountInRange(EarningsEnum.ConsumeType consumeType, Money money) {
        OrderConfigVO orderConfig = dictApi.queryOrderConfig();
        HuiFuMethod.assertRechargeAmountInRange(consumeType, money,
                orderConfig.getRechargeMinAmount(), orderConfig.getRechargeMaxAmount());
    }

    /**
     * 组装支付入参的公共部分 (订单号、金额、登录态、支付方式)
     *
     * @param amount      金额 (分), 订单金额与支付金额一致
     * @return 支付入参
     */
    private OrderPayReq buildOrderPayReq(Money amount) {
        OrderPayReq req = new OrderPayReq();
        req.setOrderNo(String.valueOf(SnowflakeGenerator.getSnowflakeId()));
        req.setOrderAmount(amount);
        req.setPayAmount(amount);
        req.setAccountId(SecurityUtils.getAccountId());
        req.setAccountName(SecurityUtils.getUsername());
        return req;
    }

    /**
     * 组装汇付支付入参
     *
     * <p>汇付侧的日期、金额换算、回调地址已由 {@code HuiFuMethod} 内部处理, 此处只做支付方式映射。</p>
     */
    private HuiFuPayReq buildHuiFuPayReq(OrderPayReq req, String tradeNo) {
        HuiFuPayReq huiFuPayReq = new HuiFuPayReq();
        huiFuPayReq.setTradeNo(tradeNo);
        huiFuPayReq.setGoodsInfo(req.getGoodsInfo());
        huiFuPayReq.setPayAmount(req.getPayAmount());
        huiFuPayReq.setConsumeType(req.getConsumeType());
        // 充值类把字典上的单笔上下限透传给 HuiFuMethod, 保证拉起三方前复核与入口校验同一份配置
        if (req.getConsumeType() != null && req.getConsumeType().isRecharge()) {
            OrderConfigVO orderConfig = dictApi.queryOrderConfig();
            huiFuPayReq.setRechargeMinAmount(orderConfig.getRechargeMinAmount());
            huiFuPayReq.setRechargeMaxAmount(orderConfig.getRechargeMaxAmount());
        }
        huiFuPayReq.setTradeType(switch (req.getPayType()) {
            case WX -> HuifuEnum.HuiFuTradeType.T_MINIAPP;
            case WX_WEB -> HuifuEnum.HuiFuTradeType.T_NATIVE;
            case ALIPAY -> HuifuEnum.HuiFuTradeType.A_NATIVE;
            default -> throw new BusinessException(BaseErrorCode.PARAM.getCode(), "不支持的支付类型");
        });
        // 微信小程序支付时回填 openId (汇付 sub_openid); 微信网页扫码不取
        if (req.getPayType() == PaymentEnum.PayType.WX) {
            String openId = StrUtil.blankToDefault(req.getWxOpenId(),
                    accountApi.queryWxOpenId(req.getAccountId()));
            huiFuPayReq.setWxOpenId(openId);
        }
        return huiFuPayReq;
    }

    private AccountPurseAlterRecordReq buildAccountPurseAlterRecord(TradeOrderInfoRes tradeOrder,
                                                                    PurseEnum.User accountType,
                                                                    PurseEnum.Type purseType,
                                                                    PurseEnum.AlterType alterType) {
        AccountPurseAlterRecordReq req = new AccountPurseAlterRecordReq();
        req.setAccountId(tradeOrder.getAccountId());
        req.setPurseType(purseType);
        req.setAccountType(accountType);
        req.setAlterType(alterType);
        req.setAmount(tradeOrder.getPayAmount());
        req.setJoinRecordKey(tradeOrder.getTradeNo());
        return req;
    }
}
