package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;

import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 结算记录表
 * @author KC
 */
@Data
public class SettleRecordVO extends BaseRes {
     /**
     * ID
     */
     private Long id;
     /**
      * 结算单号
      *
      * <p>对账/打款幂等键</p>
      */
     private String code;
     /**
      * 归属结算日期
      */
     private LocalDate settleDate;
     /**
     * 供应商ID
     */
     private Long supplierId;
     /**
     * 结算时间(版本号)
     */
     private LocalDateTime settleTime;
     /**
     * 结算金额
     */
     private Money settleMoney;
     /**
     * 结算商品数量
     */
     private Integer settleGoodsNum;
     /**
      * 货款金额
      */
     private Money goodsAmount;
     /**
      * 运费金额
      */
     private Money freightAmount;
     /**
      * 售后金额
      */
     private Money refundAmount;
     /**
      * 标签
      */
     private String label;
     /**
      * 结算单类型
      *
      * @ext 0 正常结算单 / 1 反向结算单 (售后冲正, 金额为负)
      */
     private SettleEnum.RecordType recordType;
     /**
      * 原结算单ID
      *
      * <p>仅反向结算单有值: 指向被冲正的原结算单</p>
      */
     private Long reverseOfRecordId;
     /**
      * 是否已结算
      */
     private CommonEnum.YesOrNo settled;
}