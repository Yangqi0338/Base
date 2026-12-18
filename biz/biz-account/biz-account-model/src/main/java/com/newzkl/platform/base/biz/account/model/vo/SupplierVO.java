package com.newzkl.platform.base.biz.account.model.vo;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.CompanyInfoVO;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 供应商身份视图
 *
 * <p>IdentityService SPI 的供应商传输对象，供 account 侧聚合与审核插件使用；
 * 不暴露 biz-supplier 内部 DTO/DO。</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SupplierVO extends BaseRes {

    /**
     * 供应商名称
     */
    private String name;

    /**
     * 供应商状态
     */
    private SupplierEnum.State state;

    /**
     * 资质审核状态
     */
    private AuditEnum.State auditState;

    /**
     * 企业区域编码
     */
    private String companyAreaCode;

    /**
     * 企业信息
     */
    private CompanyInfoVO companyInfo;

    /**
     * 是否缴纳保证金
     */
    private CommonEnum.YesOrNo promisePayState;

    /**
     * 保证金金额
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
     * 审核拒绝原因
     */
    private String auditRefuseReason;

    /**
     * 行业 ID 集合，逗号分隔
     */
    private String industryIdList;

    /**
     * 当前行业名称，按行业 ID 顺序以逗号分隔。
     */
    private String industryName;

    /**
     * 收货地址
     */
    private String receiveAddress;

    /**
     * 入驻时间
     */
    private LocalDateTime inTime;

    /**
     * 最近一次提交审核时间
     */
    private LocalDateTime applyTime;
}
