package com.newzkl.platform.base.biz.tenant.model.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 租户扩展信息
 */
@Data
public class TenantExt implements Serializable {

    /**
     * 关联开发者 ID
     */
    private Long developerId;
}
