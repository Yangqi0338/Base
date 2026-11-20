package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.biz.finance.model.purse.req.ServicePackagePurchaseReq;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PostMapping;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 服务套餐购买接口契约测试
 *
 * @author KC
 */
@DisplayName("服务套餐购买接口契约")
class PurseControllerServicePackageContractTest {

    @Test
    @DisplayName("购买接口路径与请求方式")
    void shouldExposePurchasePath() throws NoSuchMethodException {
        Method method = PurseController.class.getMethod("supplierPurchaseServicePackage",
                ServicePackagePurchaseReq.class);
        PostMapping mapping = method.getAnnotation(PostMapping.class);
        assertNotNull(mapping);
        assertArrayEquals(new String[]{"/supplierPurchaseServicePackage"}, mapping.value());
    }

    @Test
    @DisplayName("仅供应商可购买")
    void shouldLimitToSupplier() throws NoSuchMethodException {
        Method method = PurseController.class.getMethod("supplierPurchaseServicePackage",
                ServicePackagePurchaseReq.class);
        RoleLimit limit = method.getAnnotation(RoleLimit.class);
        assertNotNull(limit, "购买接口必须声明 @RoleLimit");
        assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.SUPPLIER}, limit.client());
    }

    @Test
    @DisplayName("购买入参包含套餐与支付方式")
    void shouldExposePurchaseFields() throws NoSuchFieldException {
        assertEquals(Long.class, ServicePackagePurchaseReq.class.getDeclaredField("packageId").getType());
        assertNotNull(ServicePackagePurchaseReq.class.getDeclaredField("payType"));
    }
}
