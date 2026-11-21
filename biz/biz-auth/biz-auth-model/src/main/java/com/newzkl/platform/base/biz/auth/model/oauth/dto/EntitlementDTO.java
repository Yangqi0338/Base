package com.newzkl.platform.base.biz.auth.model.oauth.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 登录态权益信息
 *
 * <p>登录回填用, 只承载权益名称与到期时间</p>
 *
 * @author KC
 */
@Data
public class EntitlementDTO {

    /**
     * 权益名称
     * @ext 激活时套餐名称快照
     */
    private String entitlementName;

    /**
     * 权益到期时间
     */
    private LocalDateTime expireTime;
}
