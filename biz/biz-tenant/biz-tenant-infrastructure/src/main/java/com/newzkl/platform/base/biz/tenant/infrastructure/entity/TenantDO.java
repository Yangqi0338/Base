package com.newzkl.platform.base.biz.tenant.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.tenant.model.vo.TenantExt;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import lombok.Data;
import lombok.ToString;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;
import org.dromara.mpe.autotable.annotation.UniqueIndex;

/**
 * 渠道平台客户 (租户)
 *
 * <p>总平台为渠道平台客户（二级渠道商）维护独立客户档案。</p>
 *
 * @author KC
 */
@Data
@TableName(value = "tenant", autoResultMap = true)
public class TenantDO extends BaseDO {

    /**
     * 客户名称
     */
    protected String name;

    /**
     * 租户编码
     *
     * <p>由 BusinessCodeUtil 生成的六位数字编码</p>
     */
    @UniqueIndex(name = "uk_tenant_code")
    @BusinessCode(BusinessType.TENANT)
    protected String code;

    /**
     * 关联渠道商 ID (channel 主键)
     */
    @Index
    protected Long channelId;

    /**
     * 分发调用总平台 OpenAPI 的应用 ID
     */
    protected String appId;

    /**
     * 分发调用总平台 OpenAPI 的应用密钥
     */
    @ToString.Exclude
    protected String appSecret;

    /**
     * 租户关联的开发者等扩展信息
     */
    @JsonSerializable
    protected TenantExt tenantExt;

    /**
     * 请求域名 (用于请求时的 Host/Origin 匹配，解析出 clientId)
     */
    protected String requestDomain;

    /**
     * 备注
     */
    protected String remark;
}
