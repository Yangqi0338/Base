package com.newzkl.platform.base.biz.supplier.model.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 供应商查询条件
 *
 * <p>租户范围由入口层统一处理，本查询模型不感知租户。</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SupplierQuery extends BizPageQuery {

    /**
     * 供应商名称
     */
    private String name;

    /**
     * 供应商状态列表
     */
    private List<SupplierEnum.State> stateList;

    /**
     * 审核状态列表
     */
    private List<AuditEnum.State> auditStateList;

    /**
     * 是否完成保证金
     */
    private CommonEnum.YesOrNo promisePayState;

    /**
     * 是否设置账期
     */
    private CommonEnum.YesOrNo periodSetState;

    /**
     * 企业名称
     */
    private String companyName;

    /**
     * 上级邀请人 ID
     */
    private Long inviteId;

    /**
     * 行业 ID
     */
    private Long industryId;

    /**
     * 企业地区编码
     */
    private String companyAreaCode;
}
