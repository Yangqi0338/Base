package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.biz.finance.model.purse.req.SupplierPurchaseGoodsSeatReq;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * {@code PurseController} 平台赠送接口鉴权声明测试
 *
 * <p>{@code /purse/platformGiftGoodsSeat} 直接给供应商加商品位且不收款, 越权可凭空加位,
 * 方法级必须声明 {@code @RoleLimit(client=ADMIN)}; 运行期由 {@code RoleLimitAspect} 拦截。
 * 纯反射断言, 不启动 Spring。</p>
 *
 * @author KC
 */
@DisplayName("平台赠送商品位鉴权声明")
class PurseControllerAuthTest {

    /**
     * 赠送接口必须限定管理端
     *
     * @throws NoSuchMethodException 方法缺失时失败
     */
    @Test
    @DisplayName("platformGiftGoodsSeat: 方法级限定 ADMIN 端")
    void platformGiftGoodsSeat_shouldRequireAdminClient() throws NoSuchMethodException {
        Method method = PurseController.class.getMethod("platformGiftGoodsSeat", SupplierPurchaseGoodsSeatReq.class);

        RoleLimit roleLimit = method.getAnnotation(RoleLimit.class);

        assertNotNull(roleLimit, "platformGiftGoodsSeat 必须声明 @RoleLimit");
        assertArrayEquals(new AccountEnum.Client[]{AccountEnum.Client.ADMIN}, roleLimit.client(),
                "仅管理端可调用平台赠送");
    }
}
