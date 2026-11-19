package com.newzkl.platform.base.biz.content.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 素材审核分页查询
 *
 * @author KC
 */
@Data
public class MaterialAuditPageRpcQuery extends BizPageQuery {

    /**
     * 素材业务号
     */
    private String materialNo;

    /**
     * 审核状态码列表
     */
    private List<AuditEnum.State> auditStateList;
}
