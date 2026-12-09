package com.newzkl.platform.base.biz.tenant.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.ToString;

/**
 * 租户开户后用于绑定渠道及开发者的接入信息
 */
@Data
@AllArgsConstructor
public class TenantChannelDTO {

    private Long channelId;

    private Long developerId;

    private String appId;

    @ToString.Exclude
    private String appSecret;
}
