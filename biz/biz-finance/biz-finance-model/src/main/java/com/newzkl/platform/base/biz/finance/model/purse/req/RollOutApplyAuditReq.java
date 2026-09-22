package com.newzkl.platform.base.biz.finance.model.purse.req;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.Data;

/**
 * 转出申请审核请求
 *
 * @author niu
 * @date 2023/12/23 13:56
 */
@Data
public class RollOutApplyAuditReq {

    /**
     * 转出申请id
     */
    private Long rollOutApplyId;

    /**
     * 审核状态
     */
    private AuditEnum.State auditSate;

    /**
     * 备注
     */
    private String remark;
}
