package com.newzkl.platform.base.biz.market.action.controller;

import com.newzkl.platform.base.biz.market.model.req.market.RedemptionCodeBatchCreateReq;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeBatchRes;
import com.newzkl.platform.base.biz.market.model.vo.market.RedemptionCodeRedeemRes;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 兑换码接口契约测试
 */
@DisplayName("兑换码接口契约")
class RedemptionCodeContractTest {

    @Test
    @DisplayName("兑换码接口根路径为 /market/redeemCode")
    void shouldExposeRootPath() {
        RequestMapping mapping = RedemptionCodeController.class.getAnnotation(RequestMapping.class);
        assertNotNull(mapping);
        assertArrayEquals(new String[]{"/market/redeemCode"}, mapping.value());
    }

    @Test
    @DisplayName("后台创建与兑换路径保持不变")
    void shouldExposeWritePaths() throws NoSuchMethodException {
        PostMapping create = RedemptionCodeController.class
                .getMethod("create", RedemptionCodeBatchCreateReq.class)
                .getAnnotation(PostMapping.class);
        assertArrayEquals(new String[]{"/batch/create"}, create.value());
        PostMapping redeem = RedemptionCodeController.class
                .getMethod("redeem", com.newzkl.platform.base.biz.market.model.req.market.RedemptionCodeRedeemReq.class)
                .getAnnotation(PostMapping.class);
        assertArrayEquals(new String[]{"/redeem"}, redeem.value());
    }

    @Test
    @DisplayName("创建批次仅平台端可访问")
    void shouldRestrictCreateToAdmin() throws NoSuchMethodException {
        FuncPermission permission = RedemptionCodeController.class
                .getMethod("create", RedemptionCodeBatchCreateReq.class)
                .getAnnotation(FuncPermission.class);
        assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.ADMIN}, permission.client());
    }

    @Test
    @DisplayName("兑换接口对供应商与渠道商开放")
    void shouldOpenRedeemToSaleClients() throws NoSuchMethodException {
        FuncPermission permission = RedemptionCodeController.class
                .getMethod("redeem", com.newzkl.platform.base.biz.market.model.req.market.RedemptionCodeRedeemReq.class)
                .getAnnotation(FuncPermission.class);
        assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.SUPPLIER, AccountEnum.Client.CHANNEL,
                AccountEnum.Client.MMT_CHANNEL}, permission.client());
    }

    @Test
    @DisplayName("批次创建入参包含适用对象与生成数量")
    void shouldExposeBatchWriteFields() throws NoSuchFieldException {
        Field identities = RedemptionCodeBatchCreateReq.class.getDeclaredField("applicableIdentities");
        assertEquals(List.class, identities.getType());
        Field quantity = RedemptionCodeBatchCreateReq.class.getDeclaredField("quantity");
        assertEquals(Integer.class, quantity.getType());
    }

    @Test
    @DisplayName("出参包含统计数量与权益到期时间")
    void shouldExposeResultFields() throws NoSuchFieldException {
        assertEquals(Long.class, RedemptionCodeBatchRes.class.getDeclaredField("usedCount").getType());
        assertEquals(Long.class, RedemptionCodeBatchRes.class.getDeclaredField("expiredCount").getType());
        assertNotNull(RedemptionCodeRedeemRes.class.getDeclaredField("entitlementEndTime"));
    }
}
