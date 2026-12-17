package com.newzkl.platform.base.biz.finance.application.pay.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.application.purse.service.BlockchainPackageService;
import com.newzkl.platform.base.biz.finance.application.purse.service.ComputingRechargeService;
import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.finance.application.purse.service.ServicePackagePurchaseService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.*;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.PackagePurchaseRecordDomain;
import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.HuiFuPayReq;
import com.newzkl.platform.base.biz.finance.model.pay.res.*;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayRes;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentCredentialVO;
import com.newzkl.platform.base.biz.finance.model.pay.vo.PaymentVO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.BlockchainPackagePurchaseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.ChannelPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.ServicePackagePurchaseReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseComputingPackageReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseGoodsSeatReq;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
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
    private final BlockchainPackageService blockchainPackageService;
    private final ComputingRechargeService computingRechargeService;
    private final ServicePackagePurchaseService servicePackagePurchaseService;
    private final PackagePurchaseRecordDomain packagePurchaseRecordDomain;
    private final NotifyApi notifyApi;
    private final CourseApi courseApi;
    private final AccountApi accountApi;
    private final StoreApi storeApi;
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

            // 支付单业务单号(payment.order_no): GOODS=order 表 order_no, 其余类型仅落表
            String orderNo = tradeOrder.getOrderNo();
            Long accountId = tradeOrder.getAccountId();
            EarningsEnum.ConsumeType consumeType = tradeOrder.getConsumeType();
            switch (consumeType) {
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
                    // 3、CCI/余额组合支付扣款在支付发起时已直接出账, 回调无需再动账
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
                case COMPUTING_PACKAGE:
                    // 算力套餐回调: 按订单快照额度入账, 不做金额×比例换算, 不再校验限购
                    ComputingPackageOrderInfo computingPackage = JSONUtil.toBean(tradeOrder.getOrderInfo(),
                            ComputingPackageOrderInfo.class);
                    if (computingPackage != null) {
                        computingRechargeService.addComputingPackageQuota(tradeOrder.getAccountId(),
                                tradeOrder.getIdentity(), computingPackage, tradeNo, tradeOrder.getPayType());
                        confirmPurchase(computingPackage.getPurchaseNo());
                    }
                    break;
                case SERVICE_PACKAGE:
                    // 服务套餐回调: 按当前套餐配置激活权益; 等级不一致时内部记录错误, 支付单保持成功
                    servicePackagePurchaseService.activateFromPay(tradeOrder);
                    break;
                case BLOCK_CHAIN_PACKAGE:
                    // 回调场景: 三方支付已完成, 按订单快照双槽位入账 (基础次数 + 赠送次数), 不依赖套餐目录, 已付款不再校验限购
                    // 存量旧金额充值单 (原 consumeType=10) 复用码位后仍可能进入, orderInfo 为纯金额字符串,
                    // 解析不出订单快照时阻断动账留对账 (错账不可逆, 勿静默跳过)
                    if (!JSONUtil.isTypeJSON(tradeOrder.getOrderInfo())) {
                        log.error("区块链套餐支付回调订单快照缺失, 阻断动账需对账, tradeNo={}, orderInfo={}",
                                tradeNo, tradeOrder.getOrderInfo());
                        break;
                    }
                    BlockchainPackageOrderInfo chainInfo = JSONUtil.toBean(tradeOrder.getOrderInfo(),
                            BlockchainPackageOrderInfo.class);
                    if (chainInfo == null) {
                        break;
                    }
                    blockchainPackageService.addBlockchainPackageQuota(accountId, tradeOrder.getIdentity(),
                            chainInfo, tradeOrder.getTradeNo());
                    confirmPurchase(chainInfo.getPurchaseNo());
                    break;
                case DIVIDEND_BONUS:
                    break;
                case GOODS_SEAT:
                    // 回调场景: 三方支付已完成, 只需增加商品位额度
                    GoodsSeatOrderInfo seatInfo = JSONUtil.toBean(tradeOrder.getOrderInfo(), GoodsSeatOrderInfo.class);
                    if (seatInfo == null) {
                        break;
                    }
                    if (seatInfo.getPackageId() != null && seatInfo.getPackageId() != 0L) {
                        // 套餐购买按订单快照入账, 不依赖套餐目录; 已付款不再校验限购
                        goodsSeatService.addSeatPackageQuota(accountId, tradeOrder.getIdentity(), seatInfo,
                                tradeOrder.getTradeNo());
                        confirmPurchase(seatInfo.getPurchaseNo());
                    } else if (seatInfo.getPurchaseNum() != null && seatInfo.getPurchaseNum() > 0) {
                        // 自定义数量购买: 只加额度, 不扣采购金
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

            RedisUtil.set(RedisEnum.Key.PAYMENT_STATE.getCode(consumeType.getCode(), tradeNo),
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
        // 落支付凭证: 同一支付单号不可二次拉起汇付 (幂等键 req_seq_id 固定), 重发只能回放本凭证
        savePayCredential(tradeNo, payRes);
        // 标记支付单待回调状态, 15 分钟过期
        RedisUtil.set(RedisEnum.Key.PAYMENT_STATE.getCode(req.getConsumeType().getCode(), tradeNo),
                0L, PAY_STATE_EXPIRE_MINUTES, TimeUnit.MINUTES);
        // 缓存三方支付结果
        RedisUtil.set(RedisEnum.Key.ORDER_PAY_CACHE_PRE.getCode(req.getOrderNo()), payRes, PAY_CACHE_EXPIRE_MINUTES, TimeUnit.MINUTES);
        return payRes;
    }

    /**
     * 落支付凭证
     *
     * <p>微信小程序与微信网页/支付宝的返回体系不同, 两套参数全量留存, 回放时按支付渠道取其一。
     * 凭证缺失时只告警不抛错: 本次支付已受理成功, 不能因凭证写入失败打断支付流程,
     * 该支付单后续重发会因取不到凭证而提示重新下单。</p>
     *
     * @param tradeNo 平台支付单号
     * @param payRes  汇付支付结果
     */
    private void savePayCredential(String tradeNo, HuiFuPayRes payRes) {
        if (StrUtil.isBlank(payRes.getQrCode()) && StrUtil.isBlank(payRes.getPayInfo())) {
            log.warn("汇付受理成功但未返回支付凭证, 该支付单重发将不可用: tradeNo={}, tradeType={}",
                    tradeNo, payRes.getTradeType());
            return;
        }
        PaymentCredentialVO credential = new PaymentCredentialVO();
        credential.setTradeType(payRes.getTradeType());
        credential.setPayInfo(payRes.getPayInfo());
        credential.setQrCode(payRes.getQrCode());
        credential.setTripartiteNo(payRes.getTripartiteNo());
        credential.setTradeAmount(payRes.getTradeAmount());
        credential.setVoucherAt(LocalDateTime.now());
        orderPayService.resetPayInfo(tradeNo, JSONUtil.toJsonStr(credential));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HuiFuPayRes repay(String tradeNo) {
        ThrowsException.isBlank(tradeNo, "支付单号不能为空");
        TradeOrderInfoRes payment = orderPayService.tradeOrderQuery(tradeNo);
        ThrowsException.isNull(payment, BaseErrorCode.PARAM, "支付单不存在");
        assertPaymentOwner(payment);
        // 已成功 / 已关闭的支付单不可重发: 关闭单回放旧凭证会让资金落到已终态的业务单
        PaymentEnum.PayState payState = payment.getPayState();
        ThrowsException.isTrue(PaymentEnum.PayState.SUCCESS == payState,
                FinanceErrorCode.STATE_ERROR.getCode(), "支付单已支付成功, 不能重新发起");
        ThrowsException.isTrue(PaymentEnum.PayState.CLOSED == payState,
                FinanceErrorCode.STATE_ERROR.getCode(), "支付单已关闭, 不能重新发起, 请重新下单");
        PaymentEnum.PayType payType = payment.getPayType();
        ThrowsException.isTrue(payType != PaymentEnum.PayType.WX && payType != PaymentEnum.PayType.WX_WEB
                        && payType != PaymentEnum.PayType.ALIPAY,
                BaseErrorCode.PARAM, "仅支持微信/微信网页/支付宝支付单重新发起");
        // 凭证必须存在; 不校验取消时间, 按支付单状态与已存凭证回放
        ThrowsException.isTrue(StrUtil.isBlank(payment.getPayInfo()),
                FinanceErrorCode.STATE_ERROR.getCode(), "支付凭证已失效, 请重新下单");
        // 回放首次拉起时留存的凭证, 全程不调用三方
        return buildReplayRes(payment);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closePayment(String tradeNo) {
        ThrowsException.isBlank(tradeNo, "支付单号不能为空");
        TradeOrderInfoRes payment = orderPayService.tradeOrderQuery(tradeNo);
        ThrowsException.isNull(payment, BaseErrorCode.PARAM, "支付单不存在");
        assertPaymentOwner(payment);
        PaymentEnum.PayState payState = payment.getPayState();
        if (PaymentEnum.PayState.CLOSED == payState) {
            return;
        }
        ThrowsException.isTrue(PaymentEnum.PayState.SUCCESS == payState,
                FinanceErrorCode.STATE_ERROR.getCode(), "支付单已支付成功, 不能关闭");
        ThrowsException.isTrue(PaymentEnum.PayState.PENDING != payState,
                FinanceErrorCode.STATE_ERROR.getCode(), "仅待支付支付单可关闭");

        ThrowsException.isFalse(orderPayService.closePending(tradeNo),
                FinanceErrorCode.STATE_ERROR.getCode(), "支付单状态已变更, 关闭失败");
        // 套餐支付关闭释放限购预占; 非套餐单无对应记录, 更新 0 行
        packagePurchaseRecordDomain.close(payment.getOrderNo());
        log.info("支付单主动关闭: tradeNo={}, orderNo={}", tradeNo, payment.getOrderNo());
    }

    /**
     * 按已存凭证组装支付结果
     *
     * <p>逐字段还原首次拉起的返回: 微信小程序下发 {@code payInfo}, 微信网页/支付宝下发 {@code qrCode},
     * 另一字段留空; 平台单号与金额取支付单当前值, 保证前端轮询键一致。</p>
     *
     * @param payment 支付单 (含 payInfo 凭证 JSON)
     * @return 支付结果
     */
    private HuiFuPayRes buildReplayRes(TradeOrderInfoRes payment) {
        PaymentCredentialVO credential = JSONUtil.toBean(payment.getPayInfo(), PaymentCredentialVO.class);
        ThrowsException.isNull(credential, FinanceErrorCode.STATE_ERROR, "支付凭证格式异常, 请重新下单");

        HuiFuPayRes res = new HuiFuPayRes();
        res.setTradeType(credential.getTradeType());
        // 两套体系按 tradeType 只下发其一, 与首次返回保持同形
        if (HuifuEnum.HuiFuTradeType.T_MINIAPP == credential.getTradeType()) {
            res.setPayInfo(credential.getPayInfo());
        } else {
            res.setQrCode(credential.getQrCode());
        }
        res.setTripartiteNo(StrUtil.blankToDefault(credential.getTripartiteNo(), payment.getTripartiteTradeNo()));
        res.setTradeNo(payment.getTradeNo());
        res.setTradeAmount(payment.getPayAmount() == null ? null : payment.getPayAmount().getAmount().doubleValue());
        res.setReqDate(DateUtil.date().toString("yyyyMMdd"));
        // 回放语义为「已受理」: 必须显式置成功, 否则 isSuccess() 判 respState 为否 (build 只在 null 时推导)
        res.setRespCode(HuifuEnum.BizResCode.SUCCESS.getCode());
        res.setRespState(CommonEnum.YesOrNo.YES);
        return res;
    }

    @Override
    public int closeTimeoutPayments() {
        // 只关平台支付单: 到期未支付的一律置 CLOSED, 不调汇付关单、不查汇付状态
        List<PaymentVO> payments = orderPayService.listTimeoutPending(LocalDateTime.now(), TIMEOUT_CLOSE_BATCH_SIZE);
        int closed = 0;
        for (PaymentVO payment : payments) {
            String tradeNo = payment.getTradeNo();
            try {
                if (orderPayService.closePending(tradeNo)) {
                    closed++;
                    // 套餐支付超时关闭同样释放限购预占
                    packagePurchaseRecordDomain.close(payment.getOrderNo());
                    // 组合支付扣款返还(幂等, 无扣款流水静默跳过); 返还失败留待下轮, 不影响关单
                    try {
                        accountPurseService.refundByBizNo(payment.getOrderNo());
                    } catch (Exception ex) {
                        log.warn("支付单超时关单返还组合支付扣款失败, 留待人工核查: tradeNo={}, orderNo={}", tradeNo, payment.getOrderNo(), ex);
                    }
                    log.info("支付单超时关闭: tradeNo={}, orderNo={}", tradeNo, payment.getOrderNo());
                }
            } catch (Exception e) {
                log.warn("支付单超时关闭异常, 跳过: tradeNo={}", tradeNo, e);
            }
        }
        return closed;
    }

    /**
     * 按购买单号确认购买记录
     *
     * <p>历史支付快照没有购买单号时跳过, 不做无依据的更新</p>
     *
     * @param purchaseNo 购买单号
     */
    private void confirmPurchase(String purchaseNo) {
        if (StrUtil.isBlank(purchaseNo)) {
            return;
        }
        packagePurchaseRecordDomain.confirmSuccess(purchaseNo);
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
    @DistributedLock(key = "'computingPackage:purchase:' + #req.supplierId")
    public PayBaseResult supplierPurchaseComputingPackage(SupplierPurchaseComputingPackageReq req) {
        OrderPayReq orderPayReq = computingRechargeService.purchaseComputingPackage(req);
        if (orderPayReq == null) {
            BalancePayResult payBaseResult = new BalancePayResult();
            payBaseResult.setPayState(true);
            return payBaseResult;
        }
        return orderPay(orderPayReq);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DistributedLock(key = "'servicePackage:purchase:' + #req.supplierId")
    public PayBaseResult supplierPurchaseServicePackage(ServicePackagePurchaseReq req) {
        OrderPayReq orderPayReq = servicePackagePurchaseService.purchase(req);
        if (orderPayReq == null) {
            BalancePayResult payBaseResult = new BalancePayResult();
            payBaseResult.setPayState(true);
            return payBaseResult;
        }
        return orderPay(orderPayReq);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DistributedLock(key = "'goodsSeat:purchase:' + #req.supplierId")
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
    @Transactional(rollbackFor = Exception.class)
    @DistributedLock(key = "'goodsSeat:purchase:' + #req.channelId")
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
    @DistributedLock(key = "'blockchain:purchase:' + #req.accountId")
    public PayBaseResult supplierPurchaseBlockchainPackage(BlockchainPackagePurchaseReq req) {
        OrderPayReq orderPayReq = blockchainPackageService.supplierPurchaseBlockchainPackage(req);
        if (orderPayReq == null) {
            BalancePayResult payBaseResult = new BalancePayResult();
            payBaseResult.setPayState(true);
            return payBaseResult;
        }
        return orderPay(orderPayReq);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DistributedLock(key = "'blockchain:purchase:' + #req.accountId")
    public PayBaseResult channelPurchaseBlockchainPackage(BlockchainPackagePurchaseReq req) {
        OrderPayReq orderPayReq = blockchainPackageService.channelPurchaseBlockchainPackage(req);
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
