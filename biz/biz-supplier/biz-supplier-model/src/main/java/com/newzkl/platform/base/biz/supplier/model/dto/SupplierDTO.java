package com.newzkl.platform.base.biz.supplier.model.dto;

import com.newzkl.platform.base.common.ddd.facade.CompanyInfoVO;
import com.newzkl.platform.base.biz.supplier.model.vo.SupplierExt;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 供应商内部传输模型
 *
 * <p>domain / repository / application 之间传递，不携带 DO 与持久化注解。</p>
 *
 * @author KC
 */
@Data
public class SupplierDTO implements Serializable {

    /**
     * 供应商账号 ID
     */
    private Long id;

    /**
     * 资质审核状态
     */
    private AuditEnum.State auditState;

    /**
     * 供应商状态
     */
    private SupplierEnum.State state;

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

    /** 当前行业名称，按行业 ID 顺序以逗号分隔。 */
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
     * 扩展信息
     */
    private SupplierExt ext;

    /**
     * 供应商名称
     */
    private String name;
}
