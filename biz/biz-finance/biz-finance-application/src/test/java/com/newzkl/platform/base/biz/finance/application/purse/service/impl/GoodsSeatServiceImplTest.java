package com.newzkl.platform.base.biz.finance.application.purse.service.impl;

import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.SeatPackageApi;
import com.newzkl.platform.base.biz.finance.domain.pay.service.PaymentDomain;
import com.newzkl.platform.base.biz.finance.domain.purse.service.AccountPurseDomain;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.ChannelPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseGoodsSeatReq;
import com.newzkl.platform.base.biz.finance.model.support.SeatPackageApiVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code GoodsSeatServiceImpl} 席位购买/赠送写链路测试
 *
 * <p>纯 JUnit 5 + Mockito, 不启动 Spring 容器、不连 DB。锁定四处修复:
 * ① 供应商营销金购买只扣一次营销金、只加一次席位 (不再追加 PURCHASE 扣款/加位);
 * ② 余额支付分支返回 null 交 CashPayService 回余额结果, 支付单直接置成功;
 * ③ 订单金额 orderAmount 与实付 payAmount 一致 (不再按 purchasePrice × purchaseNum 翻倍);
 * ④ 平台赠送做数量/主体校验;
 * ⑤ 商品位单位 1 分 = 1 个 (购买/赠送/扣位/退位金额均按 1 分/个, 即 Money.of(num));
 * ⑥ 渠道商商品位返还与扣减成对 (下架返位记 GOODS_POSITION_ADD, 非正数量忽略)。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("商品位应用服务")
class GoodsSeatServiceImplTest {

    private static final Long ACCOUNT_ID = 90001L;

    @Mock
    private AccountPurseDomain accountPurseDomain;

    @Mock
    private SeatPackageApi seatPackageApi;

    @Mock
    private AccountPurseConfigDomain accountPurseConfigDomain;

    @Mock
    private PaymentDomain paymentDomain;

    private GoodsSeatServiceImpl goodsSeatService;

    @BeforeEach
    void setUp() {
        goodsSeatService = new GoodsSeatServiceImpl(accountPurseDomain, seatPackageApi,
                accountPurseConfigDomain, paymentDomain);
    }

    /**
     * 自定义数量 + 营销金: 只扣一次 MARKETING、只加一次 GOODS_SEAT, 返回 null, 支付单置成功
     */
    @Test
    @DisplayName("供应商购买席位: 营销金单次扣款+单次加位, 订单金额=实付")
    void supplierPurchaseByMarketingGold() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.PURCHASE, 0L, 3);
        when(accountPurseConfigDomain.querySupplierConfig()).thenReturn(supplierConfig(100, 1));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T1");
        when(paymentDomain.alterPayState("T1", null)).thenReturn(true);

        OrderPayReq result = goodsSeatService.supplierPurchaseGoodsSeat(req);

        assertNull(result);
        // 订单金额 = 实付 = 100 分 × 3 = 300 分
        OrderPayReq payReq = capturePayReq();
        assertEquals(Money.of(300), payReq.getOrderAmount());
        assertEquals(Money.of(300), payReq.getPayAmount());
        // 营销金扣一次
        AccountPurseAlterRecordReq goldSub = captureSub();
        assertEquals(PurseEnum.Type.MARKETING, goldSub.getPurseType());
        assertEquals(PurseEnum.User.SUPPLIER, goldSub.getAccountType());
        assertEquals(Money.of(300), goldSub.getAmount());
        assertEquals("T1", goldSub.getJoinRecordKey());
        // 席位加一次 (3 个)
        AccountPurseAlterRecordReq seatAdd = captureAdd();
        assertEquals(PurseEnum.Type.GOODS_SEAT, seatAdd.getPurseType());
        assertEquals(Money.of(3), seatAdd.getAmount());
        assertEquals("T1", seatAdd.getJoinRecordKey());
        // 余额即时支付: 支付单直接置成功, 不再走 channelPurchaseGoodsSeat (不出现 PURCHASE 扣款/二次加位)
        verify(paymentDomain).alterPayState("T1", null);
    }

    /**
     * 套餐购买: 数量/价格取套餐, 订单金额=套餐总价
     */
    @Test
    @DisplayName("供应商购买席位: 套餐价格直接作为订单金额")
    void supplierPurchaseByPackage() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.PURCHASE, 9L, null);
        SeatPackageApiVO seatPackage = new SeatPackageApiVO();
        seatPackage.setSeatNum(5);
        seatPackage.setPackagePrice(Money.of("500"));
        when(seatPackageApi.seatPackageVO(9L)).thenReturn(seatPackage);
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T2");
        when(paymentDomain.alterPayState("T2", null)).thenReturn(true);

        goodsSeatService.supplierPurchaseGoodsSeat(req);

        OrderPayReq payReq = capturePayReq();
        assertEquals(Money.of("500"), payReq.getOrderAmount());
        assertEquals(Money.of("500"), payReq.getPayAmount());
        AccountPurseAlterRecordReq seatAdd = captureAdd();
        assertEquals(Money.of(5), seatAdd.getAmount());
    }

    /**
     * 三方支付: 不扣余额、不加位 (回调加位), 返回待拉起支付单
     */
    @Test
    @DisplayName("供应商购买席位: 微信支付只返回支付单")
    void supplierPurchaseByThirdPartyPay() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.WX, 0L, 2);
        when(accountPurseConfigDomain.querySupplierConfig()).thenReturn(supplierConfig(100, 1));

        OrderPayReq result = goodsSeatService.supplierPurchaseGoodsSeat(req);

        assertEquals(Money.of(200), result.getOrderAmount());
        assertEquals(Money.of(200), result.getPayAmount());
        verify(accountPurseDomain, never()).subAmount(any());
        verify(accountPurseDomain, never()).addAmount(any());
        verify(paymentDomain, never()).saveOrderPayRecord(any(), any());
    }

    /**
     * 营销金不足: 抛业务可读提示, 不加位、不改支付单状态
     */
    @Test
    @DisplayName("供应商购买席位: 营销金不足抛错且不加位")
    void supplierPurchaseMarketingGoldInsufficient() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.PURCHASE, 0L, 1);
        when(accountPurseConfigDomain.querySupplierConfig()).thenReturn(supplierConfig(100, 1));
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T3");
        doThrow(new PlatformException(BaseErrorCode.CUSTOM, "余额不足"))
                .when(accountPurseDomain).subAmount(any());

        PlatformException ex = assertThrows(PlatformException.class,
                () -> goodsSeatService.supplierPurchaseGoodsSeat(req));

        // PlatformException 的 message 由 ErrorCode 包装 (含 code 文案), 断言业务文案片段
        assertTrue(ex.getMessage().contains("营销金余额不足"));
        assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        verify(accountPurseDomain, never()).addAmount(any());
        verify(paymentDomain, never()).alterPayState(any(), any());
    }

    /**
     * 供应商ID为空: 直接拦截
     */
    @Test
    @DisplayName("供应商购买席位: supplierId 为空抛 PARAM")
    void supplierPurchaseWithoutSupplierId() {
        SupplierPurchaseGoodsSeatReq req = supplierReq(PaymentEnum.PayType.PURCHASE, 0L, 1);
        req.setSupplierId(null);

        PlatformException ex = assertThrows(PlatformException.class,
                () -> goodsSeatService.supplierPurchaseGoodsSeat(req));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        verify(accountPurseDomain, never()).subAmount(any());
    }

    /**
     * 渠道商采购金: 金额修正后订单金额=实付, 返回 null
     */
    @Test
    @DisplayName("渠道商购买席位: 采购金单次扣款+加位, 订单金额=实付")
    void channelPurchaseByPurchaseGold() {
        ChannelPurchaseGoodsSeatReq req = new ChannelPurchaseGoodsSeatReq();
        req.setChannelId(ACCOUNT_ID);
        req.setPayType(PaymentEnum.PayType.PURCHASE);
        req.setSeatPackageId(0L);
        req.setPurchaseNum(2);
        ChannelConfigVO channelConfig = new ChannelConfigVO();
        channelConfig.setSeatOriginalPrice(Money.of(100));
        channelConfig.setPurchaseMinimumNum(1);
        when(accountPurseConfigDomain.defaultChannelConfig()).thenReturn(channelConfig);
        when(paymentDomain.saveOrderPayRecord(any(), isNull())).thenReturn("T4");
        when(paymentDomain.alterPayState("T4", null)).thenReturn(true);

        OrderPayReq result = goodsSeatService.channelPurchaseGoodsSeat(req);

        assertNull(result);
        OrderPayReq payReq = capturePayReq();
        assertEquals(Money.of(200), payReq.getOrderAmount());
        assertEquals(Money.of(200), payReq.getPayAmount());
        assertEquals(PurseEnum.Type.PURCHASE, captureSub().getPurseType());
        assertEquals(Money.of(2), captureAdd().getAmount());
        // 采购金即时支付: 支付单直接置成功并回填支付时间, 购买记录不应残留「待支付」
        verify(paymentDomain).alterPayState("T4", null);
    }

    /**
     * 平台赠送: 正常数量落一条 GOODS_SEAT 进账
     */
    @Test
    @DisplayName("平台赠送: 正数加位并记流水")
    void platformGiftSuccess() {
        SupplierPurchaseGoodsSeatReq req = new SupplierPurchaseGoodsSeatReq();
        req.setSupplierId(ACCOUNT_ID);
        req.setPurchaseNum(2);

        goodsSeatService.platformGiftGoodsSeat(req);

        AccountPurseAlterRecordReq add = captureAdd();
        assertEquals(PurseEnum.User.SUPPLIER, add.getAccountType());
        assertEquals(PurseEnum.Type.GOODS_SEAT, add.getPurseType());
        assertEquals(Money.of(2), add.getAmount());
        assertEquals(PurseEnum.AlterType.PLATFORM_GIFT_GOODS_SEAT, add.getAlterType());
    }

    /**
     * 平台赠送: 数量为空/0/负数一律拦截 (负数会反向扣减席位)
     */
    @Test
    @DisplayName("平台赠送: 数量非正抛 PARAM")
    void platformGiftRejectsNonPositiveNum() {
        for (Integer purchaseNum : new Integer[]{null, 0, -1}) {
            SupplierPurchaseGoodsSeatReq req = new SupplierPurchaseGoodsSeatReq();
            req.setSupplierId(ACCOUNT_ID);
            req.setPurchaseNum(purchaseNum);

            PlatformException ex = assertThrows(PlatformException.class,
                    () -> goodsSeatService.platformGiftGoodsSeat(req));
            assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        }
        verify(accountPurseDomain, never()).addAmount(any());
    }

    /**
     * 平台赠送: 供应商ID为空拦截
     */
    @Test
    @DisplayName("平台赠送: supplierId 为空抛 PARAM")
    void platformGiftRejectsNullSupplier() {
        SupplierPurchaseGoodsSeatReq req = new SupplierPurchaseGoodsSeatReq();
        req.setPurchaseNum(1);

        PlatformException ex = assertThrows(PlatformException.class,
                () -> goodsSeatService.platformGiftGoodsSeat(req));

        assertTrue(ex.equalsCode(BaseErrorCode.PARAM));
        verify(accountPurseDomain, never()).addAmount(any());
    }

    /**
     * 提交审核扣位: 1 个 = 1 分
     */
    @Test
    @DisplayName("提交审核扣位: 1 个商品位=1 分, alterType=15")
    void supplierSubmitSubGoodsSeatShouldUseOneCentPerSeat() {
        goodsSeatService.supplierSubmitSubGoodsSeat(ACCOUNT_ID, "SPU001");

        AccountPurseAlterRecordReq sub = captureSub();
        assertEquals(PurseEnum.User.SUPPLIER, sub.getAccountType());
        assertEquals(PurseEnum.Type.GOODS_SEAT, sub.getPurseType());
        assertEquals(PurseEnum.AlterType.SUPPLIER_GOODS_POSITION_SUB, sub.getAlterType());
        assertEquals(Money.of(1), sub.getAmount());
        assertEquals("SPU001", sub.getJoinRecordKey());
    }

    /**
     * 拒绝/终止退位: 1 个 = 1 分
     */
    @Test
    @DisplayName("拒绝/终止退位: 1 个商品位=1 分, alterType=14")
    void goodsAuditFailAddGoodsSeatShouldUseOneCentPerSeat() {
        goodsSeatService.goodsAuditFailAddGoodsSeat(ACCOUNT_ID, "SPU001");

        AccountPurseAlterRecordReq refund = captureRefundAdd();
        assertEquals(PurseEnum.User.SUPPLIER, refund.getAccountType());
        assertEquals(PurseEnum.Type.GOODS_SEAT, refund.getPurseType());
        assertEquals(PurseEnum.AlterType.SUPPLIER_GOODS_POSITION_ADD, refund.getAlterType());
        assertEquals(Money.of(1), refund.getAmount());
        assertEquals("SPU001", refund.getJoinRecordKey());
    }

    /**
     * 渠道商扣位: N 个 = N 分
     */
    @Test
    @DisplayName("渠道商扣位: 3 个商品位=3 分, alterType=19")
    void channelSubGoodsSeatShouldUseOneCentPerSeat() {
        goodsSeatService.channelSubGoodsSeat(PurseEnum.User.CHANNEL, ACCOUNT_ID, 3, "SPU002");

        AccountPurseAlterRecordReq sub = captureSub();
        assertEquals(PurseEnum.User.CHANNEL, sub.getAccountType());
        assertEquals(PurseEnum.Type.GOODS_SEAT, sub.getPurseType());
        assertEquals(PurseEnum.AlterType.GOODS_POSITION_SUB, sub.getAlterType());
        assertEquals(Money.of(3), sub.getAmount());
        assertEquals("SPU002", sub.getJoinRecordKey());
    }

    /**
     * 渠道商返位: N 个 = N 分, 记 GOODS_POSITION_ADD
     */
    @Test
    @DisplayName("渠道商返位: 3 个商品位=3 分, alterType=20(GOODS_POSITION_ADD)")
    void channelAddGoodsSeatShouldUseOneCentPerSeat() {
        goodsSeatService.channelAddGoodsSeat(PurseEnum.User.CHANNEL, ACCOUNT_ID, 3, "SPU002");

        AccountPurseAlterRecordReq refund = captureRefundAdd();
        assertEquals(PurseEnum.User.CHANNEL, refund.getAccountType());
        assertEquals(PurseEnum.Type.GOODS_SEAT, refund.getPurseType());
        assertEquals(PurseEnum.AlterType.GOODS_POSITION_ADD, refund.getAlterType());
        assertEquals(Money.of(3), refund.getAmount());
        assertEquals("SPU002", refund.getJoinRecordKey());
    }

    /**
     * 渠道商返位: 数量为空/0/负数或渠道商为空一律忽略, 不落流水
     */
    @Test
    @DisplayName("渠道商返位: 数量非正或渠道商为空直接忽略")
    void channelAddGoodsSeatShouldIgnoreInvalidInput() {
        goodsSeatService.channelAddGoodsSeat(PurseEnum.User.CHANNEL, ACCOUNT_ID, null, "SPU002");
        goodsSeatService.channelAddGoodsSeat(PurseEnum.User.CHANNEL, ACCOUNT_ID, 0, "SPU002");
        goodsSeatService.channelAddGoodsSeat(PurseEnum.User.CHANNEL, ACCOUNT_ID, -1, "SPU002");
        goodsSeatService.channelAddGoodsSeat(PurseEnum.User.CHANNEL, null, 1, "SPU002");

        verify(accountPurseDomain, never()).refundAddAmount(any());
        verify(accountPurseDomain, never()).addAmount(any());
        verify(accountPurseDomain, never()).subAmount(any());
    }

    /**
     * 构造供应商购买入参
     *
     * @param payType       支付方式
     * @param seatPackageId 套餐ID (0 自定义)
     * @param purchaseNum   购买数量
     * @return 购买入参
     */
    private SupplierPurchaseGoodsSeatReq supplierReq(PaymentEnum.PayType payType, Long seatPackageId, Integer purchaseNum) {
        SupplierPurchaseGoodsSeatReq req = new SupplierPurchaseGoodsSeatReq();
        req.setSupplierId(ACCOUNT_ID);
        req.setPayType(payType);
        req.setSeatPackageId(seatPackageId);
        req.setPurchaseNum(purchaseNum);
        return req;
    }

    /**
     * 供应商全局配置 (单席费用 + 最小购买量)
     *
     * @param skuSpaceFee       单席费用 (分)
     * @param purchaseMinimumNum 最小购买量
     * @return 供应商配置
     */
    private ConfigSupplierVO supplierConfig(Integer skuSpaceFee, Integer purchaseMinimumNum) {
        ConfigSupplierVO config = new ConfigSupplierVO();
        config.setSkuSpaceFee(skuSpaceFee);
        config.setPurchaseMinimumNum(purchaseMinimumNum);
        return config;
    }

    /**
     * 捕获落库的支付单入参
     *
     * @return 支付入参
     */
    private OrderPayReq capturePayReq() {
        ArgumentCaptor<OrderPayReq> captor = ArgumentCaptor.forClass(OrderPayReq.class);
        verify(paymentDomain).saveOrderPayRecord(captor.capture(), isNull());
        return captor.getValue();
    }

    /**
     * 捕获最后一次扣款动账
     *
     * @return 动账入参
     */
    private AccountPurseAlterRecordReq captureSub() {
        ArgumentCaptor<AccountPurseAlterRecordReq> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
        verify(accountPurseDomain).subAmount(captor.capture());
        return captor.getValue();
    }

    /**
     * 捕获最后一次加额动账
     *
     * @return 动账入参
     */
    private AccountPurseAlterRecordReq captureAdd() {
        ArgumentCaptor<AccountPurseAlterRecordReq> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
        verify(accountPurseDomain).addAmount(captor.capture());
        return captor.getValue();
    }

    /**
     * 捕获退位返还动账 (refundAddAmount)
     *
     * @return 动账入参
     */
    private AccountPurseAlterRecordReq captureRefundAdd() {
        ArgumentCaptor<AccountPurseAlterRecordReq> captor = ArgumentCaptor.forClass(AccountPurseAlterRecordReq.class);
        verify(accountPurseDomain).refundAddAmount(captor.capture());
        return captor.getValue();
    }
}
