package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 订单金额归类值对象(与 order/sku_order 金额列逐字段同名对应, 转换走 BeanCopy)
 * @author fang
 */
@Data
public class OrderAmountVO implements Serializable {
     /**
      * 货款金额
      */
     private Money supplierAmount;
     /**
      * 商品金额
      */
     private Money goodsAmount;
     /**
      * 铺货金额
      */
     private Money storeAmount;
     /**
      * 运费
      */
     private Money freightAmount;
     /**
      * 优惠金额
      */
     private Money discountAmount;
     /**
      * 服务费: 渠道商应付
      */
     private Money serviceAmount;
     /**
      * 渠道商支付金额 = goodsAmount + serviceAmount + freightAmount - discountAmount
      *
      * @ext 订单级口径, 渠道商余额扣款(扣采购金)取此值, 由 {@link #refreshChannelPayAmount()} 统一计算; sku 级仍为 goodsAmount + serviceAmount
      */
     private Money channelPayAmount;
     /**
      * 订单金额(会员显示) = storeAmount + freightAmount - discountAmount
      */
     private Money totalAmount;
     /**
      * 会员支付金额
      */
     private Money payAmount;
     /**
      * 会员支付金额
      */
     @Deprecated
     public Money getMemberAmount() {
         return this.getPayAmount();
     }

     public OrderAmountVO appendAmount(OrderAmountVO amount){
         if (amount != null) {
             this.supplierAmount = this.supplierAmount.add(amount.getSupplierAmount());
             this.goodsAmount = this.goodsAmount.add(amount.getGoodsAmount());
             this.storeAmount = this.storeAmount.add(amount.getStoreAmount());
             this.freightAmount = this.freightAmount.add(amount.getFreightAmount());
             this.discountAmount = this.discountAmount.add(amount.getDiscountAmount());
             this.serviceAmount = this.serviceAmount.add(amount.getServiceAmount());
             this.channelPayAmount = this.channelPayAmount.add(amount.getChannelPayAmount());
             this.totalAmount = this.totalAmount.add(amount.getTotalAmount());
             this.payAmount = this.payAmount.add(amount.getPayAmount());
         }
         return this;
     }

     /**
      * 按订单级口径重算渠道商支付金额
      *
      * <p>渠道商应付 = 采购价(goodsAmount) + 服务费 + 运费 - 优惠, 结果不小于 0; 任一分项为空按 0 计</p>
      *
      * @return 重算后的渠道商支付金额
      */
     public Money refreshChannelPayAmount() {
         long cent = cent(this.goodsAmount) + cent(this.serviceAmount) + cent(this.freightAmount) - cent(this.discountAmount);
         this.channelPayAmount = Money.of(Math.max(0L, cent));
         return this.channelPayAmount;
     }

     private static long cent(Money money) {
         return money == null ? 0L : money.getCent();
     }

     public static OrderAmountVO buildAmount(List<OrderAmountVO> list) {
         list.addFirst(OrderAmountVO.init());
         return list.stream().reduce(OrderAmountVO::appendAmount).get();
     }

     public static OrderAmountVO init(){
         OrderAmountVO vo = new OrderAmountVO();
         vo.supplierAmount = Money.ZERO;
         vo.goodsAmount = Money.ZERO;
         vo.storeAmount = Money.ZERO;
         vo.freightAmount = Money.ZERO;
         vo.discountAmount = Money.ZERO;
         vo.serviceAmount = Money.ZERO;
         vo.channelPayAmount = Money.ZERO;
         vo.totalAmount = Money.ZERO;
         vo.payAmount = Money.ZERO;
         return vo;
     }

}