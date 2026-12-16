package com.newzkl.platform.base.biz.order.model.event;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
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
 * <p>金额按元传输; 枚举值使用对应 code</p>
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
     */
    private OrderEnum.OrderType orderType;

    /** 订单状态
     */
    private OrderEnum.State orderState;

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

    /** 订单业务区分类型 (来源含义由订阅方解释, 可空) */
    private String bizType;

    /** 订单业务参数 (约定 JSON 文本, 可空) */
    private String bizParam;

    /** 视频营销来源ID */
    private Long videoId;

    /** 业务真实发生时间(支付成功时刻, 供订阅方做时间归属) */
    private LocalDateTime occurredAt;

    /** 售出明细(每行 = 一个 SKU 订单行) */
    private List<OrderGoodsSoldItem> orderItemList;
}
