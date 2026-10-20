package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 待结算订单信息表
 * @author fang
 */
@Data
public class SettleOrderWaitVO extends BaseRes {
     /**
     * ID
     */
     private Long id;
     /**
     * 供应商ID
     */
     private Long supplierId;
     /**
     * 交易单号
     */
     private String orderNo;
     /**
     * sku订单ID
     */
     private Long skuOrderId;
     /**
      * 类型 0 商品 1 运费 2 售后冲正
      */
     private Integer type;
     /**
     * 订单结算金额
     */
     private Money orderMoney;
     /**
     * SPU_ID
     */
     private Long spuId;
     /**
     * SKU_ID
     */
     private Long skuId;
     /**
     * sku数量
     */
     private Integer skuCount;
     /**
     * 结算状态: 0 待结算, 1 已结算; 落库 0/1, 见 {@link CommonEnum.YesOrNo}
     */
     private CommonEnum.YesOrNo settleState;
     /**
     * 结算时间
     */
     private LocalDateTime settleTime;

     private String spuImg;

     private String spuName;

     private String skuName;
     /**
      * 售后状态
      */
     private RefundEnum.State refundState;
     private Long refundId;
     /**
      * 结算单ID
      *
      * <p>该待结算行被结算后回填的结算单主键, 未结算为 null</p>
      */
     private Long settleRecordId;
     /**
      * 原结算单ID
      *
      * <p>仅 type=2 售后冲正行有值: 被冲正的原结算单主键</p>
      */
     private Long sourceSettleRecordId;
     /**
      * 下单时间
      */
     private LocalDateTime createOrderTime;
}