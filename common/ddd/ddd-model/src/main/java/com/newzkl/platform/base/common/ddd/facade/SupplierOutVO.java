package com.newzkl.platform.base.common.ddd.facade;


import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.SupplierEnum;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 供应商
 * @author fang
 */
@Data
public class SupplierOutVO extends BaseRes {
     /**
     * 账号名称 (查询)
     */
     private String username;
     /**
     * 名称 (查询)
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
      * 保证金缴纳配置 promise_pay_config
      * 0 即时 1 延迟
      */
     private SupplierEnum.PromisePayConfig promisePayConfig;
     /**
     * 审批拒绝原因
     */
     private String auditRefuseReason;
     /**
     * 行业ID集合
     */
     private String industryIdList;
     /**
     * 上级甄选师ID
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
     * 总销量
     */
     private Integer goodsSaleCount;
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
      * 适配: 企业名称
      */
     private String companyName;

     public String getCompanyName(){
          return this.name;
     }
}