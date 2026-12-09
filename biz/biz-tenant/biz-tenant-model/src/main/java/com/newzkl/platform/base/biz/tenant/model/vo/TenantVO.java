package com.newzkl.platform.base.biz.tenant.model.vo;

import lombok.Data;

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
     * 请求域名
     */
    private String requestDomain;

    private String remark;

    /**
     * 租户渠道商在总平台的渠道采购金当前余额，单位为分，可为负数
     */
    private long channelPurchaseBalance;

    private LocalDateTime gmtCreate;
}
