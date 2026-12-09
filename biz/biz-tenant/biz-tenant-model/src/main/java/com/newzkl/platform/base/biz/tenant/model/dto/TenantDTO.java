package com.newzkl.platform.base.biz.tenant.model.dto;

import com.newzkl.platform.base.biz.tenant.model.vo.TenantExt;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 租户 DTO
 *
 * <p>domain 与 infrastructure 之间的数据载体，不暴露 DO。</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TenantDTO extends BaseDTO {

    /**
     * 客户名称
     */
    private String name;

    /**
     * 租户编码
     */
    private String code;

    /**
     * 渠道平台账号 ID
     */
    private Long channelId;

    /**
     * 开放平台应用 ID
     */
    private String appId;

    /**
     * 开放平台应用密钥
     */
    private String appSecret;

    /**
     * 租户扩展信息
     */
    private TenantExt tenantExt;

    /**
     * 请求域名
     */
    private String requestDomain;

    /**
     * 备注
     */
    private String remark;

    /**
     * 逻辑删除标记
     */
    private Integer delFlag;
}
