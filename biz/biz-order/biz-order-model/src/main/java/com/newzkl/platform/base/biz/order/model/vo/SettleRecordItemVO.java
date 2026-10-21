package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;

import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

/**
 * 结算记录明细 (按结算类型 × SPU 汇总)
 *
 * @author fang
 */
@Data
public class SettleRecordItemVO extends BaseRes {
     /**
      * 结算记录ID
      */
     private Long settleRecordId;
     /**
      * 结算类型
      *
      * @ext 0 商品 / 1 运费 / 2 售后冲正
      */
     private Integer settleSource;
     /**
      * SPU_ID
      */
     private Long spuId;
     /**
      * spu名称
      */
     private String spuName;
     /**
      * spu图片
      */
     private String spuImg;
     /**
      * 件数
      */
     private Integer goodsNum;
     /**
      * 货款金额
      */
     private Money goodsAmount;
     /**
      * 运费金额
      */
     private Money freightAmount;
     /**
      * 售后冲正金额
      */
     private Money refundAmount;
     /**
      * 结算金额
      */
     private Money settleMoney;
}
