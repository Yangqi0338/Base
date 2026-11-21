package com.newzkl.platform.base.biz.auth.model.oauth.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 登录态服务套餐信息
 *
 * <p>登录回填用, 只承载展示所需套餐字段</p>
 *
 * @author KC
 */
@Data
public class ServicePackageDTO {

    /**
     * 套餐等级值
     */
    private Integer levelValue;

    /**
     * 套餐等级名称
     */
    private String levelName;

    /**
     * 套餐名称
     */
    private String packageName;

    /**
     * 套餐到期时间
     */
    private LocalDateTime expireTime;
}
