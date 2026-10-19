package com.newzkl.platform.base.biz.user.action.controller;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.user.action.config.TenantConfig;
import com.newzkl.platform.base.biz.user.model.tenant.res.UserTenantRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户-租户
 *
 * <p>当前全局一个租户(不分用户), 租户 id 走 Nacos 配置热刷新</p>
 */
@RestController
@RequestMapping
public class TenantController {

    /**
     * 查询用户所属租户
     *
     * @return 用户所属租户
     */
    @GetMapping("/tenant")
    public PlatformResult<UserTenantRes> userTenant() {
        if (StrUtil.isBlank(TenantConfig.tenant)) {
            throw new PlatformException(BaseErrorCode.EXECUTE, "租户未配置(tenant)");
        }
        UserTenantRes res = new UserTenantRes();
        res.setTenant(TenantConfig.tenant);
        res.setImSwitch(Boolean.TRUE.equals(TenantConfig.imSwitch));
        return PlatformResult.success(res);
    }
}
