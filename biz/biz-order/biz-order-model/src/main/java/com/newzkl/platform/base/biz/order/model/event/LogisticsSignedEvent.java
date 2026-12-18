package com.newzkl.platform.base.biz.order.model.event;

import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 订单物流签收事件
 *
 * <p>定时任务扫描物流已签收的发货单后逐包裹发布, 一个运单号一条事件。
 * 负载自包含交易单归属与包裹信息, 供订阅方按签收动作存证或统计</p>
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LogisticsSignedEvent implements Serializable {

    /**
     * 交易单主键
     */
    private Long orderId;

    /**
     * 交易单号
     */
    private String orderNo;

    /**
     * 交易单外部单号
     */
    private String outOrderNo;

    /**
     * 快递公司名称
     */
    private String expressCompanyName;

    /**
     * 快递公司编码
     */
    private String expressCompanyCode;

    /**
     * 快递单号 (事件业务键, 一包裹一条)
     */
    private String expressNo;

    /**
     * 归属供应商账号
     */
    private Long supplierId;

    /**
     * 归属渠道商账号
     */
    private Long channelId;

    /**
     * 订单类型
     */
    private OrderEnum.OrderType orderType;

    /**
     * 物流签收时间 (取轨迹末节点时间, 解析失败取扫描时刻)
     */
    private LocalDateTime signedAt;

    /**
     * 归属门店id
     * @ext 交易单首个 SKU 行所在门店, 订单无门店维度时为 null
     */
    private Long storeId;
}
