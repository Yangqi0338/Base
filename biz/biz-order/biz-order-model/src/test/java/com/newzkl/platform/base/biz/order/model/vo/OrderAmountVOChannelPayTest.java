package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 渠道商应付口径测试 (slug96 F9: 采购价 + 服务费 + 运费 - 优惠)
 *
 * @author KC
 */
@DisplayName("渠道商应付金额重算")
class OrderAmountVOChannelPayTest {

    @Test
    @DisplayName("应付 = 采购价 + 服务费 + 运费 - 优惠, 与会员订单金额无关")
    void channelPayShouldIncludeFreightAndExcludeStorePrice() {
        OrderAmountVO amount = OrderAmountVO.init();
        amount.setGoodsAmount(Money.of(8_000L));
        amount.setServiceAmount(Money.of(300L));
        amount.setFreightAmount(Money.of(1_000L));
        amount.setDiscountAmount(Money.of(500L));
        amount.setStoreAmount(Money.of(12_000L));
        amount.setTotalAmount(Money.of(12_500L));

        assertEquals(8_800L, amount.refreshChannelPayAmount().getCent());
        assertEquals(8_800L, amount.getChannelPayAmount().getCent());
        assertEquals(12_500L, amount.getTotalAmount().getCent());
    }

    @Test
    @DisplayName("分项为空按 0 计")
    void nullPartsTreatedAsZero() {
        OrderAmountVO amount = new OrderAmountVO();
        amount.setGoodsAmount(Money.of(2_000L));

        assertEquals(2_000L, amount.refreshChannelPayAmount().getCent());
    }

    @Test
    @DisplayName("优惠超出时不为负")
    void neverNegative() {
        OrderAmountVO amount = OrderAmountVO.init();
        amount.setGoodsAmount(Money.of(100L));
        amount.setDiscountAmount(Money.of(500L));

        assertEquals(0L, amount.refreshChannelPayAmount().getCent());
    }
}
