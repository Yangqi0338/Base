package com.newzkl.platform.base.biz.supplier.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.ddd.facade.CompanyInfoVO;
import com.newzkl.platform.base.biz.supplier.model.vo.SupplierExt;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import lombok.Data;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;

/**
 * 供应商 (聚合版)
 *
 * @author KC
 */
@Data
@TableName(value = "supplier", autoResultMap = true)
public class SupplierDO extends BaseDO {

    /**
     * 审批状态
     */
    protected AuditEnum.State auditState;

    /**
     * 状态
     */
    protected SupplierEnum.State state;

    /**
     * 企业区域编码
     */
    protected String companyAreaCode;

    /**
     * 企业信息
     */
    @JsonSerializable
    protected CompanyInfoVO companyInfo;

    /**
     * 是否缴纳保证金
     */
    protected CommonEnum.YesOrNo promisePayState;

    /**
     * 保证金金额 (分)
     */
    protected Money promisePayAmount;

    /**
     * 保证金审批状态
     */
    protected AuditEnum.State promisePayAuditState;

    /**
     * 保证金缴纳配置
     */
    protected SupplierEnum.PromisePayConfig promisePayConfig;

    /**
     * 是否设置账期
     */
    protected CommonEnum.YesOrNo periodSetState;

    /**
     * 账期配置 JSON
     */
    @JsonSerializable
    protected SettlementConfigVO periodSetConfig;

    /**
     * 应付保证金金额 (分)
     */
    protected Money shouldPromisePayAmount;

    /**
     * 审批拒绝原因
     */
    protected String auditRefuseReason;

    /**
     * 行业 ID 集合
     */
    protected String industryIdList;

    /**
     * 收货地址
     */
    protected String receiveAddress;

    /**
     * 入驻时间
     */
    protected LocalDateTime inTime;

    /**
     * 扩展信息
     */
    @JsonSerializable
    protected SupplierExt ext;

    /**
     * 名称 (冗余字段)
     */
    protected String name;
}
