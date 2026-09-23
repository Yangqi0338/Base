package com.newzkl.platform.base.biz.finance.application.pay.service.impl;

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
import com.newzkl.platform.base.biz.finance.model.pay.res.CourseOrderInfo;
import com.newzkl.platform.base.biz.finance.model.pay.res.SeatPackageOrderInfo;
import com.newzkl.platform.base.biz.finance.model.pay.res.StoreOrderInfo;
import com.newzkl.platform.base.biz.finance.model.pay.res.TradeOrderInfoRes;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.ChannelPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.BalancePayRes;
import com.newzkl.platform.base.common.core.model.enums.CacheKey;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.facade.*;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    private final PaymentDomain orderPayService;
    private final AccountPurseDomain accountPurseService;
    private final AccountPurseConfigDomain accountPurseConfigService;
    private final GoodsSeatService goodsSeatService;
    private final NotifyApi notifyApi;
    private final CourseApi courseApi;
    private final AccountApi accountApi;
    private final StoreApi storeApi;
    private final PackOrderApi packOrderApi;
    private final OrderApi orderApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void alterPayState(String tradeNo, String thirdOrderNo) {
        // 1、更新支付状态,flag表示是否更新成功
        boolean flag = orderPayService.alterPayState(tradeNo, thirdOrderNo);
        if (flag) {
            TradeOrderInfoRes tradeOrder = orderPayService.tradeOrderQuery(tradeNo);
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
                    accountPurseConfigService.alterChannelNowChargeConfig(accountId, (int) tradeOrder.getPayAmount().getCent());
                    break;
                case GOODS:
                    // 2、其他消费支付成功后发送mq消息(occurredAt=交易单支付时间, 供 BI 宽表 eventTime 使用);
                    //    channelId=该订单渠道分销来源(Biz-order 支付成功态反查), 供 BI 渠道商订单归属
                    //    identity=支付单身份(存量单无身份沿用 CHANNEL), 供余额支付编排扣对钱包
                    AccountEnum.Identity identity = tradeOrder.getIdentity() != null
                            ? tradeOrder.getIdentity() : AccountEnum.Identity.CHANNEL;
                    Long orderId = orderApi.orderIdByOrderNo(identity, orderNo);
                    Long payOrderChannelId = orderApi.orderMemberPay(orderId);
                    notifyApi.orderPaySuccess(identity, orderId, tradeOrder.getPayAmount().getAmount(),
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
                    Long storeType = storeOrderInfo.getStoreType();
                    String address = storeOrderInfo.getAddress();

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
                    storeApi.openStore(accountId, storeType, storeName, address);
                    break;
                case COURSE:
                    // 解析课程订单信息, 写入课程-用户拥有关系
                    CourseOrderInfo courseOrderInfo = JSONUtil.toBean(tradeOrder.getOrderInfo(), CourseOrderInfo.class);
                    if (courseOrderInfo != null && courseOrderInfo.getCourseId() != null) {
                        courseApi.paySuccess(courseOrderInfo.getCourseId(), accountId, courseOrderInfo.getCourseNum());
                    }
                    break;
                default:
                    break;
            }

            RedisUtil.set(StrUtil.format(CacheKey.PAYMENT_STATE, consumeType.getCode(), tradeNo),
                    1L, PAY_STATE_EXPIRE_MINUTES, TimeUnit.MINUTES);
        }
    }

    @Override
//    @DistributedLock(key = "'orderPay:' + #req.tradeNo")
    @Transactional(rollbackFor = Exception.class)
    public HuiFuPayRes orderPay(OrderPayReq req) {
        // 1、命中支付结果缓存则直接返回, 避免同一订单重复拉起三方支付
//        HuiFuPayRes cached = RedisUtil.get(RedisEnum.Key.ORDER_PAY_CACHE_PRE.getCode(req.getOrderNo()));
//        if (cached != null) {
//            return cached;
//        }
        // 2、落库业务支付单; 收款方分账信息暂不启用, 传 null
        String tradeNo = orderPayService.saveOrderPayRecord(req, null);
        // 3、请求汇付聚合正扫
        HuiFuPayRes payRes = HuiFuMethod.pay(buildHuiFuPayReq(req, tradeNo));
        // 4、三方受理成功则回填三方交易号
        if (StrUtil.isNotBlank(payRes.getTripartiteNo())) {
            orderPayService.resetTripartiteTradeNo(tradeNo, payRes.getTripartiteNo());
        }
        // 5、标记支付单待回调状态, 15 分钟过期
        RedisUtil.set(StrUtil.format(CacheKey.PAYMENT_STATE, req.getConsumeType().getCode(), payRes.getTradeNo()),
                0L, PAY_STATE_EXPIRE_MINUTES, TimeUnit.MINUTES);
        // 6、缓存三方支付结果
        RedisUtil.set(RedisEnum.Key.ORDER_PAY_CACHE_PRE.getCode(req.getOrderNo()), payRes, PAY_CACHE_EXPIRE_MINUTES, TimeUnit.MINUTES);
        return payRes;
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
        huiFuPayReq.setTradeType(switch (req.getPayType()) {
            case WX -> HuifuEnum.HuiFuTradeType.T_MINIAPP;
            case ALIPAY -> HuifuEnum.HuiFuTradeType.A_NATIVE;
            default -> throw new PlatformException(BaseErrorCode.PARAM);
        });
        // 微信支付时回填 openId (汇付 sub_openid), 按账号从身份表查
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
