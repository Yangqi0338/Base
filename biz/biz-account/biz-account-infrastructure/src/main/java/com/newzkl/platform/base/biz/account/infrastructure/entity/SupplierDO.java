package com.newzkl.platform.base.biz.account.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.account.model.vo.CompanyInfoVO;
import com.newzkl.platform.base.biz.account.model.vo.SupplierExt;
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
 * 供应商
 *
 * @author fang
 */
@Data
@TableName(autoResultMap = true)
public class SupplierDO extends BaseDO {
    /**
     * 审批状态
     */
    private AuditEnum.State auditState;
    /**
     * 状态
     */
    private SupplierEnum.State state;
    /**
     * 企业区域编码
     */
    private String companyAreaCode;
    /**
     * 企业信息
     */
    @JsonSerializable
    private CompanyInfoVO companyInfo;
    /**
     * 是否缴纳保证金
     */
    private CommonEnum.YesOrNo promisePayState;
    /**
     * 保证金金额
     * @ext 金额(分)
     */
    private Money promisePayAmount;
    /**
     * 保证金审批状态
     */
    private AuditEnum.State promisePayAuditState;
    /**
     * 保证金缴纳配置
     * @ext 保证金缴纳配置
     */
    private SupplierEnum.PromisePayConfig promisePayConfig;
    /**
     * 是否设置账期
     */
    private CommonEnum.YesOrNo periodSetState;
    /**
     * 账期配置JSON
     */
    @JsonSerializable
    private SettlementConfigVO periodSetConfig;
    /**
     * 应付保证金金额
     * @ext 金额(分)
     */
    private Money shouldPromisePayAmount;
    /**
     * 审批拒绝原因
     */
    private String auditRefuseReason;
    /**
     * 行业ID集合
     */
    private String industryIdList;
    /**
     * 结算配置
     */
    private String settlementConfigVO;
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
    @JsonSerializable
    private SupplierExt ext;

    /* ------------------------- 冗余 ------------------------- */
    /**
     * 名称
     * @ext 冗余字段
     */
    private String name;
}
