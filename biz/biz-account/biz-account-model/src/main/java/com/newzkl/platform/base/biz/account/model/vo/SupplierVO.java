package com.newzkl.platform.base.biz.account.model.vo;

import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 供应商
 *
 * @author fang
 */
@Data
public class SupplierVO extends BaseRes {
    /**
     * 账号名称 (查询)
     */
    private String username;
    /**
     * 企业名称 (查询)
     */
    private String name;
    /**
     * 状态 (查询)
     */
    private SupplierEnum.State state;
    /**
     * 审批状态 (查询) (0,"待用户提交";1,"待审核";2,"通过",3,"未通过")
     */
    private AuditEnum.State auditState;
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
     * 企业区域编码
     *
     * <p>与 {@code supplier.company_area_code} 一一对应。缺此字段时 {@code vo2Res} / {@code vo2DTO}
     * 无源可拷, 详情与纯净详情会把企业区域恒定输出为 null</p>
     */
    private String companyAreaCode;
    /**
     * 行业ID集合
     */
    private String industryIdList;
    /**
     * 上级ID
     */
    private Long inviteAccountId;
    /**
     * 商品总数
     */
    private Integer goodsTotalCount;
    /**
     * 售卖中的商品
     */
    private Integer goodsOnSaleCount;
    /**
     * 总金额
     */
    private Money goodsSaleAmount;
    /**
     * 月金额
     */
    private Money monthGoodsSaleAmount;
    /**
     * 总销量
     */
    private Integer goodsSaleCount;
    /**
     * 月销量
     */
    private Integer monthGoodsSaleCount;
    /**
     * 总成交销量
     */
    private Integer goodsDealCount;
    /**
     * 待售卖的商品
     */
    private Integer goodsNotSaleCount;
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
    /**
     * 联表:邀请码
     */
    private String yqm;
    /**
     * 联表:真实姓名
     */
    private String realName;
    /**
     * 联表:角色ID集合
     */
    private String roleIdList;
    /**
     * 适配: 企业名称
     */
    private String companyName;
    /**
     * 总成交笔数
     */
    private Integer totalOrderNumber;
    /**
     * 总售后笔数
     */
    private Integer totalRefundNumber;
    /**
     * 总售后金额
     */
    private Money totalRefundAmount;

    /**
     * @return 进度状态
     */
    public Integer getCompanyState() {
        //信息审核
        if (ObjectUtil.equals(1, this.auditState)) {
            return 1;
        }
        //保证金审核
        else if (ObjectUtil.equals(2, this.auditState) && (ObjectUtil.equals(3, this.promisePayAuditState) || ObjectUtil.equals(1, this.promisePayAuditState))) {
            return 2;
        }

        //审核成功
        else if (ObjectUtil.equals(2, this.auditState) && ObjectUtil.equals(2, this.promisePayAuditState)) {
            return 3;
        }
        //账户注册(都不属于以上状态)
        return 0;
    }

    public String getCompanyName() {
        return this.name;
    }
}