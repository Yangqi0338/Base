package com.newzkl.platform.base.biz.supplier.model.req;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import lombok.Data;

/**
 * 供应商修改请求
 *
 * @author fang
 */
@Data
public class SupplierReq extends BaseReq {

    /**
     * 上级甄选师 ID
     */
    private Long inviteId;

    /**
     * 账号名称
     */
    private String username;

    /**
     * 审批状态
     */
    private AuditEnum.State auditState;
}
