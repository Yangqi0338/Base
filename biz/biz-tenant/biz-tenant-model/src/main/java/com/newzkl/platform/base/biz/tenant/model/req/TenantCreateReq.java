package com.newzkl.platform.base.biz.tenant.model.req;

import com.newzkl.platform.base.common.core.utils.common.PatternUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 租户创建请求
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class TenantCreateReq extends TenantSaveReq {

    /**
     * 渠道账号的登录手机号
     */
    @NotBlank(message = "渠道账号手机号不能为空")
    @Pattern(regexp = PatternUtil.MOBILE, message = "手机号格式错误")
    private String phone;
}
