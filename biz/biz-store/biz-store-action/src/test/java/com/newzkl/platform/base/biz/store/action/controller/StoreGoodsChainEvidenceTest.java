package com.newzkl.platform.base.biz.store.action.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.newzkl.platform.base.biz.store.model.query.DistributionRandomQuery;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.DistributionRandomVO;
import com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class StoreGoodsChainEvidenceTest {

    @Test
    void distributionDetailIsMarkedForChainEvidence() throws NoSuchMethodException {
        assertNotNull(StoreGoodsController.class
                .getMethod("getDistributionGoodsDetail", Long.class, Long.class)
                .getAnnotation(ChainEvidenceView.class));
    }

    @Test
    void randomDistributionListIsMarkedForChainEvidence() throws NoSuchMethodException {
        assertNotNull(StoreGoodsController.class
                .getMethod("randomSelectedGoodsList", DistributionRandomQuery.class)
                .getAnnotation(ChainEvidenceView.class));
    }

    @Test
    void distributionDetailUsesSpuIdForGoodsAuditEvidence() {
        assertGoodsAuditEvidence(DistributionGoodsDetailRes.class, "spuId");
        assertNull(field(DistributionGoodsDetailRes.class, "goodsId").getAnnotation(ChainBizNoField.class));
    }

    @Test
    void randomDistributionUsesSpuIdInsteadOfDistributionGoodsId() {
        assertGoodsAuditEvidence(DistributionRandomVO.class, "spuId");
        assertNull(field(DistributionRandomVO.class, "goodsId").getAnnotation(ChainBizNoField.class));
    }

    @Test
    void randomDistributionDoesNotExposeInternalSpuId() throws Exception {
        DistributionRandomVO goods = new DistributionRandomVO();
        goods.setGoodsId(10L);
        Field spuId = field(DistributionRandomVO.class, "spuId");
        assertNotNull(spuId, "随机铺货出参缺少内部 spuId 字段");
        spuId.setAccessible(true);
        spuId.set(goods, 9527L);
        ObjectMapper objectMapper = new ObjectMapper();

        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(goods));

        assertFalse(json.has("spuId"));
        assertEquals(10L, json.get("goodsId").asLong());
    }

    private static void assertGoodsAuditEvidence(Class<?> type, String name) {
        Field field = field(type, name);
        assertNotNull(field, () -> type.getSimpleName() + "." + name + " 字段缺失");
        ChainBizNoField annotation = field.getAnnotation(ChainBizNoField.class);
        assertNotNull(annotation, () -> type.getSimpleName() + "." + name + " 缺少存证取号注解");
        assertEquals(BlockchainEnum.BizType.GOODS_AUDIT, annotation.bizType());
        assertEquals(PurseEnum.User.SUPPLIER, annotation.accountType());
    }

    private static Field field(Class<?> type, String name) {
        return Arrays.stream(type.getDeclaredFields())
                .filter(field -> field.getName().equals(name))
                .findFirst()
                .orElse(null);
    }
}
