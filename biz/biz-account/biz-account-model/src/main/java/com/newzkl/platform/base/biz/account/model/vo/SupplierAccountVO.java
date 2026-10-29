package com.newzkl.platform.base.biz.account.model.vo;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 供应商（含账号联表信息）视图
 *
 * @author fang
 */
@Data
public class SupplierAccountVO extends BaseRes {

    /**
     * 角色ID
     */
    private AccountEnum.Identity identity;
    /**
     * 角色名称
     */
    private String roleName;
    /**
     * 账号名称 (查询)
     */
    private String username;
    /**
     * 企业名称 (查询)
     */
    private String name;
    /**
     * 联表: 真实姓名 (account.real_name)
     */
    private String realName;

    /**
     * 状态 (查询)
     */
    private SupplierEnum.State state;
    /**
     * 审批状态 (查询) (0,"待用户提交";1,"待审核";2,"通过",3,"未通过")
     */
    private AuditEnum.State auditState;
    /**
     * 企业区域
     */
    private String companyAreaCode;
    /**
     * 企业信息
     */
    private CompanyInfoVO companyInfo;
    /**
     * 是否缴纳保证金 (查询)
     */
    private CommonEnum.YesOrNo promisePayState;
    /**
     * 保证金金额
     */
    private Money promisePayAmount;
    /**
     * 保证金审批状态 (0,"待用户提交";1,"待审核";2,"通过",3,"未通过")
     */
    private AuditEnum.State promisePayAuditState;
    /**
     * 保证金缴纳配置 promise_pay_config
     * 0 即时 1 延迟
     */
    private SupplierEnum.PromisePayConfig promisePayConfig;
    /**
     * 是否设置账期 (查询)
     */
    private CommonEnum.YesOrNo periodSetState;
    /**
     * 账期配置JSON
     * orderType 0 订单完成 1 收货完成
     * dataType 0 每月固定 1 商品审核
     * dataOne 每月固定日期
     * dataTwo 商品审核周期
     */
    private SettlementConfigVO periodSetConfig;
    /**
     * 应付保证金金额
     */
    private Money shouldPromisePayAmount;
    /**
     * 主体类型 (查询)
     */
    private Integer bodyType;
    /**
     * 审批拒绝原因
     */
    private String auditRefuseReason;
    /**
     * 行业ID集合
     */
    private String industryIdList;
    /**
     * 邀请人
     */
    private Long inviteId;
    /**
     * 收货地址
     */
    private String receiveAddress;
    /**
     * 入驻时间
     */
    private LocalDateTime inTime;
    /**
     * 扩展信息
     */
    @JsonUnwrapped
    private SupplierExt ext;
}