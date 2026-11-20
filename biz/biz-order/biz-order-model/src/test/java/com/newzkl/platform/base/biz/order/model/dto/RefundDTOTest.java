package com.newzkl.platform.base.biz.order.model.dto;

import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.biz.order.model.req.RefundItemCommand;
import com.newzkl.platform.base.biz.order.model.vo.OrderAmountVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderSkuInfo;
import com.newzkl.platform.base.biz.order.model.vo.OrderSpuInfo;
import com.newzkl.platform.base.biz.order.model.vo.RefundItemVO;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link RefundDTO#init} 退款金额口径测试 (2026-10-20 签字 A3)
 *
 * <p>覆盖: 整退 / 部分退 2/5 / 多 SKU 尾差 / 优惠 / 运费(一律退且只计一次) / 服务费不退。</p>
 *
 * @author KC
 */
@DisplayName("售后单金额折算")
class RefundDTOTest {

    private static final long SERVICE_FEE_CENT = 123L;

    @Test
    @DisplayName("整退: C端退实付(已扣优惠), 渠道商返毛利, 供应商反向采购价, 运费只计一次")
    void fullRefundShouldUseSignedAlgorithm() {
        SkuOrderVO sku = sku(1001L, 5, 10_000L, 6_000L, 5_000L, 500L, 800L);
        OrderRes order = order(sku);
        RefundDTO refund = refund(order, Map.of(1001L, refundInfo(1001L, 5, 0, 0)), Money.of(800L), item(1001L, null));

        RefundItemVO item = refund.getItem().get(0);
        assertEquals(5, item.getCount());
        assertEquals(5, item.getOrderCount());
        assertEquals(9_500L, item.getRefundAmount().getCent());
        assertEquals(4_000L, item.getChannelMarginAmount().getCent());
        assertEquals(6_000L, item.getSupplierReverseAmount().getCent());
        assertEquals(5_000L, item.getSupplierAmount().getCent());

        assertEquals(10_300L, refund.getRefundAmount().getCent(), "C端退款 = 铺货10000−优惠500+运费800");
        assertEquals(800L, refund.getFreightAmount().getCent(), "运费整单只计一次, 不并入行实付");
        assertEquals(4_000L, refund.getChannelMarginAmount().getCent(), "渠道商返(销售价−采购价)");
        assertEquals(6_000L, refund.getSupplierReverseAmount().getCent(), "供应商反向=采购价");
        assertEquals(6_000L, refund.getGoodsAmount().getCent());
        assertEquals(10_000L, refund.getStoreAmount().getCent());
        assertEquals(5_000L, refund.getSupplierAmount().getCent());
        assertEquals(SERVICE_FEE_CENT, refund.getServiceAmount().getCent(), "服务费只记录, 不返还");
    }

    @Test
    @DisplayName("部分退 2/5: 各行金额按比例折算, 运费仍全额退")
    void partialRefund2Of5ShouldScale() {
        SkuOrderVO sku = sku(1001L, 5, 10_000L, 6_000L, 5_000L, 500L, 800L);
        RefundDTO refund = refund(order(sku), Map.of(1001L, refundInfo(1001L, 5, 0, 0)),
                Money.of(800L), item(1001L, 2));

        RefundItemVO item = refund.getItem().get(0);
        assertEquals(2, item.getCount());
        assertEquals(3_800L, item.getRefundAmount().getCent(), "(10000−500)×2/5");
        assertEquals(1_600L, item.getChannelMarginAmount().getCent(), "(10000−6000)×2/5");
        assertEquals(2_400L, item.getSupplierReverseAmount().getCent(), "6000×2/5");
        assertEquals(2_000L, item.getSupplierAmount().getCent(), "5000×2/5");
        assertEquals(4_600L, refund.getRefundAmount().getCent(), "3800 + 运费800");
        assertEquals(4_000L, refund.getStoreAmount().getCent(), "头部铺货额同样折算");
        assertEquals(2_400L, refund.getGoodsAmount().getCent());
        assertEquals(2_000L, refund.getSupplierAmount().getCent());
    }

    @Test
    @DisplayName("多 SKU 分位尾差: 各行取整合计 = 总发生额四舍五入, 尾差落末行")
    void multiSkuRoundingResidueShouldFallOnLastLine() {
        SkuOrderVO first = sku(1001L, 2, 1L, 0L, 0L, 0L, 0L);
        SkuOrderVO second = sku(1002L, 2, 1L, 0L, 0L, 0L, 0L);
        RefundDTO refund = refund(order(first, second),
                Map.of(1001L, refundInfo(1001L, 2, 0, 0), 1002L, refundInfo(1002L, 2, 0, 0)),
                Money.ZERO, item(1001L, 1), item(1002L, 1));

        // 每行精确 0.5 分 → HALF_UP 各 1 分; 合计精确 1 分, 尾差 −1 落末行
        assertEquals(1L, refund.getItem().get(0).getRefundAmount().getCent());
        assertEquals(0L, refund.getItem().get(1).getRefundAmount().getCent());
        assertEquals(1L, refund.getRefundAmount().getCent(), "合计不得超过精确值四舍五入");
    }

    @Test
    @DisplayName("行内已带运费快照时也不重复计: 运费只在传入的整单运费里加一次")
    void freightSnapshotShouldNotBeCountedTwice() {
        // 行金额 freightAmount=800 仅是建单快照, init 不再从行里累加
        SkuOrderVO sku = sku(1001L, 1, 10_000L, 6_000L, 5_000L, 0L, 800L);
        RefundDTO refund = refund(order(sku), Map.of(1001L, refundInfo(1001L, 1, 0, 0)),
                Money.of(800L), item(1001L, null));

        assertEquals(10_800L, refund.getRefundAmount().getCent(), "10000 + 800, 而非 10000+800+800");
        assertEquals(800L, refund.getFreightAmount().getCent());
    }

    @Test
    @DisplayName("多 SKU 全退: 毛利/反向/退款分别为各行合计")
    void multiSkuFullRefundShouldSum() {
        SkuOrderVO first = sku(1001L, 2, 4_000L, 2_400L, 2_000L, 0L, 500L);
        SkuOrderVO second = sku(1002L, 1, 3_000L, 1_500L, 1_200L, 300L, 0L);
        RefundDTO refund = refund(order(first, second),
                Map.of(1001L, refundInfo(1001L, 2, 0, 0), 1002L, refundInfo(1002L, 1, 0, 0)),
                Money.of(500L), item(1001L, null), item(1002L, null));

        assertEquals(7_200L, refund.getRefundAmount().getCent(), "4000+3000−300+运费500");
        assertEquals(3_100L, refund.getChannelMarginAmount().getCent(), "(4000−2400)+(3000−1500)");
        assertEquals(3_900L, refund.getSupplierReverseAmount().getCent(), "2400+1500");
        assertEquals(3_200L, refund.getSupplierAmount().getCent(), "2000+1200");
        assertEquals(500L, refund.getFreightAmount().getCent());
    }

    @Test
    @DisplayName("count=0 视为整行退款; 退款比例为 1")
    void zeroCountShouldMeanFullLine() {
        SkuOrderVO sku = sku(1001L, 3, 3_000L, 1_800L, 1_500L, 0L, 0L);
        RefundDTO refund = refund(order(sku), Map.of(1001L, refundInfo(1001L, 3, 0, 0)),
                Money.ZERO, item(1001L, 0));

        assertEquals(3, refund.getItem().get(0).getCount());
        assertEquals(3_000L, refund.getItem().get(0).getRefundAmount().getCent());
        assertEquals(1_200L, refund.getChannelMarginAmount().getCent());
    }

    @Test
    @DisplayName("退款初始化保留视频营销来源")
    void shouldKeepVideoMarketingSource() {
        OrderRes order = order(sku(1001L, 1, 1_000L, 800L, 500L, 0L, 0L));
        order.setVideoId(99L);

        RefundDTO refund = refund(order, Map.of(1001L, refundInfo(1001L, 1, 0, 0)),
                Money.ZERO, item(1001L, 1));

        assertEquals(99L, refund.getVideoId());
    }

    // ---------------------------------------------------------------- helpers

    private static RefundDTO refund(OrderRes order, Map<Long, SkuRefundDTO> skuRefundResMap,
                                    Money freightAmount, RefundItemCommand... items) {
        RefundCommand command = new RefundCommand();
        command.setOrderNo(order.getOrderNo());
        command.setRefundType(RefundEnum.RefundType.MONEY);
        command.setIdentity(AccountEnum.Identity.MEMBER);
        command.setRefundItemCommandList(List.of(items));
        RefundDTO refund = new RefundDTO();
        refund.init(command, order, skuRefundResMap, freightAmount);
        return refund;
    }

    private static RefundItemCommand item(Long skuId, Integer count) {
        RefundItemCommand command = new RefundItemCommand();
        command.setSkuId(skuId);
        command.setCount(count);
        return command;
    }

    private static OrderRes order(SkuOrderVO... skus) {
        OrderRes order = new OrderRes();
        order.setId(9_000L);
        order.setOrderNo("ORDER-1");
        order.setOrderType(OrderEnum.OrderType.MEMBER);
        order.setStoreId(11L);
        order.setMemberId(22L);
        order.setSupplierId(33L);
        order.setChannelId(44L);
        OrderAmountVO amount = OrderAmountVO.init();
        amount.setServiceAmount(Money.of(SERVICE_FEE_CENT));
        order.setAmount(amount);
        OrderSpuInfo mainSpu = new OrderSpuInfo();
        mainSpu.setId("900");
        mainSpu.setChannelType(SpuEnum.ChannelType.SELECTION);
        order.setSpuInfoList(List.of(mainSpu));
        order.setSkuOrderList(List.of(skus));
        return order;
    }

    private static SkuOrderVO sku(Long skuId, int count, long storeCent, long goodsCent, long supplierCent,
                                  long discountCent, long freightCent) {
        SkuOrderVO sku = new SkuOrderVO();
        sku.setSkuId(skuId);
        sku.setSpuId(900L);
        sku.setCount(count);
        OrderSkuInfo skuInfo = new OrderSkuInfo();
        skuInfo.setId(skuId);
        skuInfo.setStorePrice(Money.of(storeCent / count));
        sku.setSkuInfo(skuInfo);
        OrderSpuInfo spuInfo = new OrderSpuInfo();
        spuInfo.setId("900");
        spuInfo.setChannelType(SpuEnum.ChannelType.SELECTION);
        sku.setSpuInfo(spuInfo);
        OrderAmountVO amount = OrderAmountVO.init();
        amount.setStoreAmount(Money.of(storeCent));
        amount.setGoodsAmount(Money.of(goodsCent));
        amount.setSupplierAmount(Money.of(supplierCent));
        amount.setDiscountAmount(Money.of(discountCent));
        amount.setFreightAmount(Money.of(freightCent));
        sku.setAmount(amount);
        return sku;
    }

    private static SkuRefundDTO refundInfo(Long skuId, int orderCount, int refundedCount, int refundingCount) {
        SkuRefundDTO dto = new SkuRefundDTO();
        dto.setSkuId(skuId);
        dto.setSpuId(900L);
        dto.setSkuOrderNo("SKU-ORDER-" + skuId);
        dto.setSkuOrderState(OrderEnum.State.WAIT_RECEIVE);
        dto.setOrderCount(orderCount);
        dto.setRefundedCount(refundedCount);
        dto.setRefundingCount(refundingCount);
        dto.setDeliverCount(orderCount);
        return dto;
    }
}
