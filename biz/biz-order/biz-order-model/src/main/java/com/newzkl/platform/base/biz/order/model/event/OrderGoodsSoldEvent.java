package com.newzkl.platform.base.biz.order.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单商品售出事件(订单全部支付成功, 整单一条消息)
 *
 * <p>负载即"这单卖出了什么": 订单头 + 每行 SKU 的原子字段(数量/金额/归属供应商/归属渠道商)。
 * 生产端只做投影不做筛选或聚合, 订阅方按需取维度自行归集(渠道维、供应商维、商品维均可从本负载还原)</p>
 *
 * <p>金额一律为 Money; 枚举一律落 code, 不落枚举实例</p>
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderGoodsSoldEvent implements Serializable {

    /** 订单主键 */
    private Long orderId;

    /** 交易单号 */
    private String orderNo;

    /** 下单主体账号(渠道商) */
    private Long channelId;

    /** 下单会员账号 */
    private Long memberId;

    /** 归属门店主键 */
    private Long storeId;

    /** 订单类型
     * @ext 取 {@code OrderEnum.OrderType#getCode()}
     */
    private Integer orderType;

    /** 订单状态
     * @ext 取 {@code OrderEnum.State#getCode()}; 支付成功事件恒为"待发货"侧状态
     */
    private Integer orderState;

    /** 订单总额 */
    private Money totalAmount;

    /** 订单货款额 */
    private Money goodsAmount;

    /** 订单供货额 */
    private Money supplierAmount;

    /** 订单铺货额 */
    private Money storeAmount;

    /** 订单服务费 */
    private Money serviceAmount;

    /** 订单运费 */
    private Money freightAmount;

    /** 订单优惠额 */
    private Money discountAmount;

    /** 渠道商实付额 */
    private Money channelPayAmount;

    /** 订单实付额 */
    private Money payAmount;

    /** 支付时刻 */
    private LocalDateTime payTime;

    /** 业务真实发生时间(支付成功时刻, 供订阅方做时间归属) */
    private LocalDateTime occurredAt;

    /** 售出明细(每行 = 一个 SKU 订单行) */
    private List<OrderGoodsSoldItem> orderItemList;
}