package com.newzkl.platform.base.common.ddd.model.enums.blockchain;

import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum.BizType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * {@code BlockchainEnum.BizType} 契约测试
 *
 * <p>数值码与事件键是线上契约: 断言用字面量钉死, 防止误改导致存量数据错位;
 * event 字面量同时守护与 MQ.Tag 常量的同步 (core-model 不依赖 core-mq-model, 编译期查不出漂移)</p>
 *
 * @author noah
 */
@DisplayName("存证业务类型: 数值码 + 事件键契约钉死")
class BlockchainEnumBizTypeTest {

    @Test
    @DisplayName("码值契约: 1 商品审核 / 2 订单支付 / 3 物流发货")
    void codes_areStable() {
        assertEquals(1, BizType.GOODS_AUDIT.getCode());
        assertEquals(2, BizType.ORDER_PAY.getCode());
        assertEquals(3, BizType.LOGISTICS_DELIVERY.getCode());
    }

    @Test
    @DisplayName("事件键契约: 与发送方 MQ tag 字面量一致")
    void events_areStable() {
        assertEquals("goods:spu:audit:pass", BizType.GOODS_AUDIT.getEvent());
        assertEquals("goodsorder:paysuccess", BizType.ORDER_PAY.getEvent());
        assertEquals("order:delivery", BizType.LOGISTICS_DELIVERY.getEvent());
    }

    @Test
    @DisplayName("码值契约: 7 证书签发 / 8 渠道商选品 / 9 商品信息修改审核通过 / 10 渠道商结算分润入账")
    void newSceneCodes_areStable() {
        assertEquals(7, BizType.CERTIFICATE_ISSUE.getCode());
        assertEquals(8, BizType.GOODS_DISTRIBUTION.getCode());
        assertEquals(9, BizType.GOODS_MODIFY.getCode());
        assertEquals(10, BizType.CHANNEL_SETTLE.getCode());
    }

    @Test
    @DisplayName("新场景事件键契约: 与发送方 MQ tag 字面量一致")
    void newSceneEvents_areStable() {
        assertEquals("certificate:issued", BizType.CERTIFICATE_ISSUE.getEvent());
        assertEquals("goods:distribution", BizType.GOODS_DISTRIBUTION.getEvent());
        assertEquals("goods:spu:modify:audit:pass", BizType.GOODS_MODIFY.getEvent());
        assertEquals("finance:channel:income", BizType.CHANNEL_SETTLE.getEvent());
    }

    @Test
    @DisplayName("新场景归属角色: 证书/选品/结算=渠道商, 商品修改=供应商")
    void newSceneChainRoles_areStable() {
        assertEquals(List.of(PurseEnum.User.CHANNEL), BizType.CERTIFICATE_ISSUE.getChainRoles());
        assertEquals(List.of(PurseEnum.User.CHANNEL), BizType.GOODS_DISTRIBUTION.getChainRoles());
        assertEquals(List.of(PurseEnum.User.SUPPLIER), BizType.GOODS_MODIFY.getChainRoles());
        assertEquals(List.of(PurseEnum.User.CHANNEL), BizType.CHANNEL_SETTLE.getChainRoles());
    }

    @Test
    @DisplayName("存量订单场景追加渠道商归属: 四订单节点 chainRoles 均含供应商+渠道商")
    void orderScenesChainRoles_containChannel() {
        assertEquals(List.of(PurseEnum.User.SUPPLIER, PurseEnum.User.CHANNEL), BizType.ORDER_PAY.getChainRoles());
        assertEquals(List.of(PurseEnum.User.SUPPLIER, PurseEnum.User.CHANNEL), BizType.LOGISTICS_DELIVERY.getChainRoles());
        assertEquals(List.of(PurseEnum.User.SUPPLIER, PurseEnum.User.CHANNEL), BizType.LOGISTICS_SIGNED.getChainRoles());
        assertEquals(List.of(PurseEnum.User.SUPPLIER, PurseEnum.User.CHANNEL), BizType.ORDER_RECEIVE.getChainRoles());
        assertEquals(List.of(PurseEnum.User.SUPPLIER), BizType.ORDER_SETTLE.getChainRoles());
    }

    @Test
    @DisplayName("of: 码反查枚举, null/未知码返回 null")
    void of_resolvesCode() {
        assertEquals(BizType.GOODS_AUDIT, BizType.of(1));
        assertEquals(BizType.LOGISTICS_DELIVERY, BizType.of(3));
        assertNull(BizType.of(null));
        assertNull(BizType.of(99));
    }
}
