package com.newzkl.platform.base.biz.order.model.support.api.order;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author KC
 * 
 * @date
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RefundPassEvent implements Serializable {
    /**
     * 主键
     */
    private Long id;
    /**
     * 订单号
     */
    private String orderNo;
    /**
     * 订单主键(供应商交易/商品销售退款维度)
     */
    private Long orderId;
    /**
     * 视频营销来源ID
     */
    private Long videoId;
    /**
     * 渠道商ID
     */
    private Long channelId;
    /**
     * 订单类型，用于区分会员订单与渠道商采购单
     */
    private OrderEnum.OrderType orderType;
    /**
     * 供应商ID
     */
    private Long supplierId;
    /**
     * 订单归属门店
     */
    private Long storeId;
    /**
     * (0,"待渠道商审核"),(2,"待供应商审核"),(4,"待提交物流"),(6,"待确认收货"),(7,"待平台介入"),(8,"平台介入中"),(9,"退款中"),(10,"已完成"),(-2,"已拒绝"),(-4,"已关闭"),
     */
    private RefundEnum.State refundState;
    /**
     * 售后类型 0仅退款 1退货退款
     */
     private RefundEnum.RefundType refundType;
    /**
     * 售后运费金额
     */
    private Money freightAmount;
    /**
     * 售后金额
     */
    private Money refundAmount;
    /**
     * 货款金额
     */
    private Money supplierAmount;
    /**
     * 选品金额
     */
    private Money goodsAmount;
    /**
     * 铺货金额
     */
    private Money storeAmount;
    /**
     * 售后原因
     */
    private String reason;
    /**
     * 申请说明
     */
    private String remark;
    /**
     * 申请图片
     */
    private String images;
    /**
     * 联系电话
     */
    private String phone;
    /**
     * 物流公司名称
     */
    private String freightCompanyName;
    /**
     * 物流单号
     */
    private String freightNo;
    /**
     * 收货状态
     */
    private Integer takeDeliveryState;
    /**
     * 退款状态
     */
    private Integer payState;
    /**
     * 审核完成时间
     */
    private LocalDateTime auditTime;
    /**
     * 售后完成时间
     */
    private LocalDateTime refundTime;
    /**
     * 来源状态
     */
    private Integer fromState;
    /**
     * 审核日志
     */
    private String auditLog;
    /**
     * 售后流转状态
     */
    private String refundStateLog;
    /**
     * 售后明细
     */
    private List<Item> item;
    /**
     * 业务真实发生时间(退款通过时刻; BI 宽表 eventTime 口径)
     */
    private LocalDateTime occurredAt;

    @Data
    public static class Item implements Serializable {
        /**
         * sku订单ID
         */
        private Long skuOrderId;
        private String spuImg;
        private String spuName;
        private String skuSaleAttribute;
        /**
         * spuId
         */
        private Long spuId;
        /**
         * skuId
         */
        private Long skuId;
        /**
         * 退款数量
         */
        private Integer count;
        /**
         * 购买数量
         */
        private Integer orderCount;
        /**
         * 已售后数量
         */
        private Integer refundedCount;
        /**
         * 售后金额
         */
        private Integer refundAmount;
        /**
         * 供应商货款金额(退款金额口径)
         */
        private Money supplierAmount;
        /**
         * 品牌主键(退款明细可选快照)
         */
        private Long brandId;
    }
}
