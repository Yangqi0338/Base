package com.newzkl.platform.base.biz.account.model.res;

import com.newzkl.platform.base.common.ddd.facade.CompanyInfoVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 供应商审核出参
 *
 * <p>审核列表/详情专用瘦出参，只透出审核决策必需字段。</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SupplierAuditRes extends BaseRes {

    /**
     * 账号名称
     */
    private String username;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 角色身份
     */
    private AccountEnum.Identity identity;

    /**
     * 供应商状态
     */
    private SupplierEnum.State state;

    /**
     * 资质审核状态
     */
    private AuditEnum.State auditState;

    /**
     * 企业资质信息
     */
    private CompanyInfoVO companyInfo;

    /**
     * 企业区域编码
     */
    private String companyAreaCode;

    /**
     * 是否缴纳保证金
     */
    private CommonEnum.YesOrNo promisePayState;

    /**
     * 保证金实缴金额
     */
    private Money promisePayAmount;

    /**
     * 保证金审核状态
     */
    private AuditEnum.State promisePayAuditState;

    /**
     * 保证金缴纳配置
     */
    private SupplierEnum.PromisePayConfig promisePayConfig;

    /**
     * 是否设置账期
     */
    private CommonEnum.YesOrNo periodSetState;

    /**
     * 账期配置
     */
    private SettlementConfigVO periodSetConfig;

    /**
     * 应付保证金金额
     */
    private Money shouldPromisePayAmount;

    /**
     * 审批拒绝原因
     */
    private String auditRefuseReason;

    /**
     * 行业 ID 集合
     */
    private String industryIdList;

    /**
     * 当前行业名称，按行业 ID 顺序以逗号分隔。
     */
    private String industryName;

    /**
     * 上级邀请人 ID
     */
    private Long inviteId;

    /**
     * 最近一次提交审核时间
     */
    private LocalDateTime applyTime;
}
