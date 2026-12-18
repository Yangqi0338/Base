package com.newzkl.platform.base.biz.tenant.model.req;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 租户创建/更新请求
 *
 * @author KC
 */
@Data
public class TenantSaveReq {

    /**
     * 主键, 更新时必填
     */
    private Long id;

    /**
     * 客户名称
     */
    @NotBlank(message = "客户名称不能为空")
    private String name;

    /**
     * 请求域名 (多个用分号分隔)
     */
    @NotBlank(message = "请求域名不能为空")
    private String requestDomain;

    /**
     * 备注
     */
    private String remark;
}
