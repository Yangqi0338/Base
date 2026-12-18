package com.newzkl.platform.base.biz.account.model.req;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 供应商查询条件
 *
 * <p>IdentityService SPI 查询对象，account / plugin 只依赖本对象，不感知 biz-supplier 内部查询模型。</p>
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
public class SupplierQuery extends BizPageQuery {

    /**
     * 供应商状态集合
     */
    private List<SupplierEnum.State> stateList;

    /**
     * 是否缴纳保证金
     */
    private CommonEnum.YesOrNo promisePayState;

    /**
     * 是否设置账期
     */
    private CommonEnum.YesOrNo periodSetState;

    /**
     * 账号名称
     */
    private String username;

    /**
     * 资质审核状态集合
     */
    private List<AuditEnum.State> auditStateList;

    /**
     * 设置单个资质审核状态
     *
     * @param auditState 审核状态
     */
    public void setAuditState(AuditEnum.State auditState) {
        this.auditStateList = doWrapperList(auditStateList, auditState);
    }

    /**
     * 企业名称
     */
    private String companyName;

    /**
     * 设置单个供应商状态
     *
     * @param state 供应商状态
     */
    public void setState(SupplierEnum.State state) {
        this.stateList = doWrapperList(stateList, state);
    }

    /**
     * 邀请人 ID
     */
    private Long inviteId;

    /**
     * 行业 ID
     */
    private Long industryId;

    /**
     * 企业区域编码
     */
    private String companyAreaCode;
}
