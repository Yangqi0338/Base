package com.newzkl.platform.base.biz.tenant.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * 租户视图对象
 *
 * @author KC
 */
@Data
public class TenantVO {

    private Long id;

    private String name;

    /**
     * 租户编码
     */
    private String code;

    /**
     * 渠道平台账号 ID (租户采购金账户)
     */
    private Long channelId;

    /**
     * 渠道平台应用 ID
     */
    private String appId;

    /**
     * 渠道平台应用密钥
     */
    private String appSecret;

    /**
     * 请求域名
     */
    private String requestDomain;

    private String remark;

    /**
     * 租户渠道采购金余额
     */
    private Money channelPurchaseBalance;

    /**
     * 供应商数量
     */
    private Long supplierCount;

    /**
     * 售出商品件数
     */
    private Long goodsCount;

    /**
     * 成交金额
     */
    private Money tradeAmount;

    private LocalDateTime gmtCreate;
}
