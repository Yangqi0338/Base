package com.newzkl.platform.base.common.ddd.model.properties;

import com.newzkl.platform.base.common.ddd.model.enums.account.EntitlementEnum;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * 权益门禁配置
 *
 * <p>运行模式与扩展白名单 URL 可由 Nacos 配置覆盖</p>
 *
 * @author KC
 */
@Configuration
@ConfigurationProperties(prefix = "platform.entitlement")
public class EntitlementProperties {

    /**
     * 门禁运行模式
     */
    public static EntitlementEnum.GateMode gateMode = EntitlementEnum.GateMode.ENFORCE;

    /**
     * 扩展白名单 URL, 支持列表或逗号分隔
     *
     * <p>供应商自行注册后，在开通服务套餐前可访问这些必要接口。</p>
     */
    public static List<String> freeUrls = new ArrayList<>(List.of(
            "/auth/**",
            "/error",
            "/audit/supplier/submit",
            "/user/supplier/supplierBaseEdit",
            "/user/supplier/base",
            "/user/supplier/supplier",
            "/user/supplier/addIndustry",
            "/goods/catalog/industry/pageIndustry",
            "/admin/common/getRegion",
            "/admin/common/pictureUpToken",
            "/admin/config/customerServiceGet",
            "/account/entitlement/current",
            "/permission/mine",
            "/market/virtualPackage/salePage",
            "/market/virtualPackage/saleDetail",
            "/market/redeemCode/redeem",
            "/purse/queryAccountPurse",
            "/purse/queryPackagePurchaseRecords",
            "/purse/supplierPurchaseServicePackage"));

    /**
     * 设置门禁运行模式
     *
     * @param gateMode 运行模式
     */
    public void setGateMode(EntitlementEnum.GateMode gateMode) {
        EntitlementProperties.gateMode = gateMode;
    }

    /**
     * 设置扩展白名单 URL
     *
     * @param freeUrls 白名单 URL
     */
    public void setFreeUrls(List<String> freeUrls) {
        EntitlementProperties.freeUrls = freeUrls == null ? new ArrayList<>() : new ArrayList<>(freeUrls);
    }
}
