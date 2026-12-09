package com.newzkl.platform.base.biz.tenant.action.config;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.tenant.infrastructure.tenant.TenantTable;
import lombok.Data;

/**
 * 租户表注册测试实体
 *
 * @author KC
 */
@Data
@TenantTable
@TableName("tenant_test_table")
public class TenantTestDO {

    private Long id;
}
