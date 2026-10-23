package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.SeatPackageApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.finance.model.pay.res.SeatPackageOrderInfo;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayRes;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.ChannelPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.support.SeatPackageApiVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.facade.BalancePayResult;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.facade.PayBaseResult;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 商品位应用服务实现
 *
 * <p>合并原 GoodsSeatSupplierServiceImpl / GoodsSeatChannelServiceImpl 编排与
 * GoodsSeatDomainImpl 动账: 内部不再直调 {@code AccountPurseRepository}, 全部动账走
 * {@code AccountPurseDomain} 的 addAmount/subAmount/refundAddAmount (doPurseAmount
 * 金额操作 + 变动记录一体)。「余额不足返回 false」契约由捕获 doPurseAmount 的
 * {@link PlatformException} 兑现; 编排场景余额不足改抛业务可读提示</p>
 *
 * <p><b>商品位单位 (94 裁决)</b>: {@code GOODS_SEAT} 账户复用资金账户的 {@code amount} 列装
 * 「商品位个数」, <b>1 分 = 1 个商品位</b> (即 {@code Money.of(N)} 即 N 个)。
 * 因此: 购买/赠送 N 个 = {@code Money.of(N)}; 提交审核扣、拒绝/终止退各 1 个 =
 * {@code Money.of(1)}。<b>查询出参不直接给前端 Money</b>: 账户查询 {@code AccountPurseVO}
 * 额外下发整型 {@code seatNum} (= 分值, 仅 GOODS_SEAT 有值), 前端直接按 seatNum 展示。</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GoodsSeatServiceImpl implements GoodsSeatService {

    private final AccountPurseDomain accountPurseDomain;
    private final SeatPackageApi seatPackageApi;
    private final AccountPurseConfigDomain accountPurseConfigDomain;
    private final PaymentDomain paymentDomain;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderPayReq supplierPurchaseGoodsSeat(SupplierPurchaseGoodsSeatReq req) {
        Long supplierId = req.getSupplierId();
        if (supplierId == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "供应商ID不能为空");
        }
        Long seatPackageId = req.getSeatPackageId();
        PaymentEnum.PayType payType = req.getPayType();
        Integer purchaseNum = req.getPurchaseNum();

        if (seatPackageId != null && seatPackageId != 0L) {
            // 选定套餐: 数量与价格取套餐 (跨域 biz-goods)
            SeatPackageApiVO seatPackage = seatPackageApi.seatPackageVO(seatPackageId);
            if (seatPackage == null) {
                throw new PlatformException(BaseErrorCode.PARAM, "错误的席位套餐");
            }
            req.setPurchaseNum(seatPackage.getSeatNum());
            req.setPurchasePrice(seatPackage.getPackagePrice());
        } else {
            // 自定义套餐: 校验最小量, 单价取供应商配置商品位费用
            if (purchaseNum == null || purchaseNum <= 0) {
                throw new PlatformException(BaseErrorCode.PARAM, "购买数量不大于0");
            }
            ConfigSupplierVO supplierConfig = accountPurseConfigDomain.querySupplierConfig();
            if (supplierConfig == null) {
                log.info("supplierPurchaseGoodsSeat - 未配置SUPPLIER_CONFIG全局配置");
                throw new PlatformException(BaseErrorCode.SERVER);
            }
            Integer purchaseMinimumNum = supplierConfig.getPurchaseMinimumNum();
            if (purchaseMinimumNum != null && purchaseNum < purchaseMinimumNum) {
                throw new PlatformException(BaseErrorCode.PARAM, "购买数量不能小于最小购买数量" + purchaseMinimumNum);
            }
            req.setSeatPackageName("自定义套餐");
            req.setPurchasePrice(Money.of(supplierConfig.getSkuSpaceFee()).multiply(purchaseNum));
        }

        Money totalFee = req.getPurchasePrice();
        if (!totalFee.greaterThanZero()) {
            throw new PlatformException(BaseErrorCode.PARAM, "实付金额不大于0");
        }

        String orderInfo = JSONUtil.toJsonStr(TransferUtils.transfer(req, SeatPackageOrderInfo::new));
        // 席位购买无优惠: 订单金额即实付金额 (purchasePrice 已是总价, 不能再乘数量, 否则订单金额翻倍)
        OrderPayReq orderPayReq = buildOrderPayReq(supplierId, totalFee, totalFee,
                orderInfo, "商品席位购买", payType, EarningsEnum.ConsumeType.GOODS_SEAT);

        if (PaymentEnum.PayType.PURCHASE == payType) {
            // 营销金即时结算: 先落支付单拿 tradeNo 作关联键, 再扣营销金 + 加商品位额度
            String tradeNo = paymentDomain.saveOrderPayRecord(orderPayReq, null);
            req.setJoinRecordKey(tradeNo);
            if (!deductGoldAndAddSeat(supplierId, PurseEnum.User.SUPPLIER, PurseEnum.Type.MARKETING,
                    totalFee, req.getPurchaseNum(), tradeNo)) {
                throw new PlatformException(BaseErrorCode.PARAM, "营销金余额不足");
            }
            // 余额即时支付无三方回调: 支付单直接置成功, 避免残留「待支付」单; 商品位已由
            // deductGoldAndAddSeat 一次性加足, 不能再走 channelPurchaseGoodsSeat (会二次扣 PURCHASE 并二次加位)
            if (!paymentDomain.alterPayState(tradeNo, null)) {
                throw new PlatformException(BaseErrorCode.SERVER, "支付单状态更新失败");
            }
            // null 表示余额已扣且加位完成, 由 CashPayService 直接回余额支付结果
            return null;
        }
        return orderPayReq;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderPayReq channelPurchaseGoodsSeat(ChannelPurchaseGoodsSeatReq req) {
        Long channelId = req.getChannelId();
        Long seatPackageId = req.getSeatPackageId();
        PaymentEnum.PayType payType = req.getPayType();
        Integer purchaseNum = req.getPurchaseNum();

        if (seatPackageId != null && seatPackageId != 0L) {
            // 选定套餐: 数量与价格取套餐 (跨域 biz-goods)
            SeatPackageApiVO seatPackage = seatPackageApi.seatPackageVO(seatPackageId);
            if (seatPackage == null) {
                throw new PlatformException(BaseErrorCode.PARAM, "错误的席位套餐");
            }
            req.setPurchaseNum(seatPackage.getSeatNum());
            req.setPurchasePrice(seatPackage.getPackagePrice());
        } else {
            // 自定义套餐: 校验最小量, 单价取渠道配置原价
            if (purchaseNum == null || purchaseNum <= 0) {
                throw new PlatformException(BaseErrorCode.PARAM, "购买数量不大于0");
            }
            ChannelConfigVO channelConfig = accountPurseConfigDomain.defaultChannelConfig();
            if (channelConfig == null) {
                log.info("channelPurchaseGoodsSeat - 未配置CHANNEL_CONFIG全局配置");
                throw new PlatformException(BaseErrorCode.SERVER);
            }
            Integer purchaseMinimumNum = channelConfig.getPurchaseMinimumNum();
            Money seatOriginalPrice = channelConfig.getSeatOriginalPrice();
            if (NumberUtil.compare(purchaseNum, purchaseMinimumNum) < 0) {
                throw new PlatformException(BaseErrorCode.PARAM, "购买数量不能小于最小购买数量" + purchaseMinimumNum);
            }
            req.setSeatPackageName("自定义套餐");
            req.setPurchasePrice(seatOriginalPrice.multiply(purchaseNum));
        }

        Money totalFee = req.getPurchasePrice();
        if (!totalFee.greaterThanZero()) {
            throw new PlatformException(BaseErrorCode.PARAM, "实付金额不大于0");
        }

        String orderInfo = JSONUtil.toJsonStr(TransferUtils.transfer(req, SeatPackageOrderInfo::new));
        // 席位购买无优惠: 订单金额即实付金额 (purchasePrice 已是总价, 不能再乘数量)
        OrderPayReq orderPayReq = buildOrderPayReq(channelId, totalFee, totalFee,
                orderInfo, "商品席位购买", payType, EarningsEnum.ConsumeType.GOODS_SEAT);

        if (PaymentEnum.PayType.PURCHASE == payType) {
            // 采购金即时结算: 先落支付单拿关联键, 再扣采购金 + 加商品位额度
            req.setJoinRecordKey(paymentDomain.saveOrderPayRecord(orderPayReq, null));
            if (!deductGoldAndAddSeat(channelId, PurseEnum.User.getByRole(SecurityUtils.getIdentity()),
                    PurseEnum.Type.PURCHASE, totalFee, req.getPurchaseNum(), req.getJoinRecordKey())) {
                throw new PlatformException(BaseErrorCode.PARAM, "采购金余额不足");
            }
            return null;
        }
        return orderPayReq;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void platformGiftGoodsSeat(SupplierPurchaseGoodsSeatReq req) {
        if (req.getSupplierId() == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "供应商ID不能为空");
        }
        // 赠送数量按「商品位个数」入账, 必须为正数: 0 会落无意义流水, 负数会反向扣减席位
        if (req.getPurchaseNum() == null || req.getPurchaseNum() <= 0) {
            throw new PlatformException(BaseErrorCode.PARAM, "赠送数量必须大于0");
        }
        accountPurseDomain.addAmount(buildRecordReq(req.getSupplierId(), PurseEnum.User.SUPPLIER,
                PurseEnum.Type.GOODS_SEAT, Money.of(req.getPurchaseNum()),
                PurseEnum.AlterType.PLATFORM_GIFT_GOODS_SEAT, req.getJoinRecordKey()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void supplierSubmitSubGoodsSeat(Long supplierId, String spuCode) {
        // 额度不足(命中 0 行)对齐源 SUB_GOODS_SEAT_FAIL 拦截语义, 换成业务可读提示
        try {
            accountPurseDomain.subAmount(buildRecordReq(supplierId, PurseEnum.User.SUPPLIER,
                    PurseEnum.Type.GOODS_SEAT, Money.of(1),
                    PurseEnum.AlterType.SUPPLIER_GOODS_POSITION_SUB, spuCode));
        } catch (PlatformException e) {
            throw new PlatformException(BaseErrorCode.PARAM, "剩余商品位不足，请充值");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void channelSubGoodsSeat(Long channelId, Integer num, String joinRecordKey) {
        if (channelId == null || num == null || num <= 0) {
            return;
        }
        // 额度不足(命中 0 行)对齐 supplierSubmitSubGoodsSeat 语义, 换成业务可读提示
        try {
            accountPurseDomain.subAmount(buildRecordReq(channelId, PurseEnum.User.CHANNEL,
                    PurseEnum.Type.GOODS_SEAT, Money.of(num),
                    PurseEnum.AlterType.GOODS_POSITION_SUB, joinRecordKey));
        } catch (PlatformException e) {
            throw new PlatformException(BaseErrorCode.PARAM, "剩余商品位不足，请充值");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void channelAddGoodsSeat(Long channelId, Integer num, String joinRecordKey) {
        if (channelId == null || num == null || num <= 0) {
            return;
        }
        // 与 channelSubGoodsSeat 成对: 扣位用 subAmount, 返位用无痕回滚的 refundAddAmount,
        // 记 GOODS_POSITION_ADD(商品下架返还商品位), 同一 joinRecordKey(铺货行主键) 可对账
        accountPurseDomain.refundAddAmount(buildRecordReq(channelId, PurseEnum.User.CHANNEL,
                PurseEnum.Type.GOODS_SEAT, Money.of(num),
                PurseEnum.AlterType.GOODS_POSITION_ADD, joinRecordKey));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void goodsAuditFailAddGoodsSeat(Long supplierId, String spuCode) {
        // 审核未通过返还席位 = 退回增加, 与扣减成对无痕 (同 spuCode 关联)
        accountPurseDomain.refundAddAmount(buildRecordReq(supplierId, PurseEnum.User.SUPPLIER,
                PurseEnum.Type.GOODS_SEAT, Money.of(1),
                PurseEnum.AlterType.SUPPLIER_GOODS_POSITION_ADD, spuCode));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean channelPurchaseGoodsSeat(Long channelId, Integer purchaseNum, Money totalFee,
                                            PaymentEnum.PayType payMode, AccountEnum.Identity identity,
                                            String joinRecordKey) {
        PurseEnum.User purseUser = PurseEnum.User.getByRole(identity);

        // 采购金抵扣: 扣渠道商采购金; 余额不足按原契约返回 false
        if (PaymentEnum.PayType.PURCHASE == payMode) {
            try {
                accountPurseDomain.subAmount(buildRecordReq(channelId, purseUser,
                        PurseEnum.Type.PURCHASE, totalFee,
                        PurseEnum.AlterType.GOODS_POSITION_BUY, joinRecordKey));
            } catch (PlatformException e) {
                return false;
            }
        }

        // 增加商品位额度 (三方支付已扣款, 只加额度)
        accountPurseDomain.addAmount(buildRecordReq(channelId, purseUser,
                PurseEnum.Type.GOODS_SEAT, Money.of(purchaseNum),
                PurseEnum.AlterType.GOODS_POSITION_BUY, joinRecordKey));
        return true;
    }

    /**
     * 扣金科目 + 加商品位额度 (各记一条变动, 带支付单号关联键), 金科目余额不足返回 false
     *
     * @param accountId 账户 id
     * @param accountType 客户类型
     * @param goldPurseType 金科目 (供应商营销金 / 渠道商采购金)
     * @param totalFee 总价
     * @param purchaseNum 商品位数量
     * @param joinRecordKey 关联支付单号
     * @return 扣减成功返回 true
     */
    private boolean deductGoldAndAddSeat(Long accountId, PurseEnum.User accountType, PurseEnum.Type goldPurseType,
                                         Money totalFee, Integer purchaseNum, String joinRecordKey) {
        try {
            accountPurseDomain.subAmount(buildRecordReq(accountId, accountType, goldPurseType, totalFee,
                    PurseEnum.AlterType.GOODS_POSITION_BUY, joinRecordKey));
        } catch (PlatformException e) {
            return false;
        }
        accountPurseDomain.addAmount(buildRecordReq(accountId, accountType, PurseEnum.Type.GOODS_SEAT,
                Money.of(purchaseNum), PurseEnum.AlterType.GOODS_POSITION_BUY, joinRecordKey));
        return true;
    }

    /**
     * 组装 OrderPayReq 公共字段
     */
    private OrderPayReq buildOrderPayReq(Long accountId, Money payAmount, Money goodsAmount,
                                         String orderInfo, String goodsInfo,
                                         PaymentEnum.PayType payType, EarningsEnum.ConsumeType consumeType) {
        OrderPayReq req = new OrderPayReq();
        req.setOrderNo(String.valueOf(SnowflakeGenerator.getSnowflakeId()));
        req.setConsumeType(consumeType);
        req.setOrderAmount(goodsAmount);
        req.setPayAmount(payAmount);
        req.setOrderInfo(orderInfo);
        req.setGoodsInfo(goodsInfo);
        req.setAccountId(accountId);
        req.setAccountName(SecurityUtils.getUsername());
        req.setPayType(payType);
        // 下单身份落支付单: 三方回调按身份定钱包类型, 缺失回调动账会拒执
        req.setIdentity(SecurityUtils.getIdentity());
        return req;
    }

    /**
     * 组装账户变动记录请求 (动账 + 记录一体, 即 doPurseAmount 入参)
     *
     * @param accountId 账户 id
     * @param accountType 客户类型
     * @param purseType 账户(钱包)类型
     * @param amount 变动额度
     * @param alterType 变动语义类型
     * @param joinRecordKey 关联支付单号等业务键
     * @return 变动记录请求
     */
    private AccountPurseAlterRecordReq buildRecordReq(Long accountId, PurseEnum.User accountType,
                                                      PurseEnum.Type purseType, Money amount,
                                                      PurseEnum.AlterType alterType,
                                                      String joinRecordKey) {
        AccountPurseAlterRecordReq req = new AccountPurseAlterRecordReq();
        req.setAccountId(accountId);
        req.setAccountType(accountType);
        req.setPurseType(purseType);
        req.setAmount(amount);
        req.setAlterType(alterType);
        req.setJoinRecordKey(joinRecordKey);
        return req;
    }
}
