package com.newzkl.platform.base.biz.account.action.config;

import com.newzkl.platform.base.common.ddd.model.enums.account.EntitlementEnum;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * 供应商权益门禁配置
 *
 * <p>运行模式与扩展白名单均可由 Nacos 配置覆盖, 未配置时默认强制执行并放行认证与供应商必需接口</p>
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
     * <p>默认放行供应商未开通权益时的必需能力: 入驻审核、自助资料、行业与地区基础数据、
     * 图片上传凭证、客服信息、权益与可售套餐查询、个人权限树、营销金余额查询、套餐购买/续费、兑换码核销、自身财务记录</p>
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
