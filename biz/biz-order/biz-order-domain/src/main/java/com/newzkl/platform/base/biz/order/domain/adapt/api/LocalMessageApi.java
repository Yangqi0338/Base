package com.newzkl.platform.base.biz.order.domain.adapt.api;

import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.req.DeliverCommand;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 本地消息出站端口
 *
 * <p>迁移: 原 {@code @DubboReference ILocalMessageFacade}(new-scm scm-message-rpc) 幻想跨域接口,
 * Base 单体现态下抽为本地端口, 由 infra 实现直接经 {@code MQUtil} 投递(本地消息表 + MQ)。
 * 将来拆服务时改 impl 为远程 consumer, 领域/应用层零改动。</p>
 *
 * @author KC
 */
public interface LocalMessageApi {

    /**
     * 发布订单创建(下单)事件
     *
     * <p>语义 = 平台「订单数」+1, 仅增不减。订单状态为 NEW(**非已支付**), 由下单汇聚点
     * {@code OrderDomainImpl.createOrder} 调用。</p>
     *
     * @param orderId    订单主键
     * @param amount     订单交易额(下单时)
     * @param occurredAt 下单时刻(业务真实发生时间)
     */
    void publishOrderCreated(Long orderId, Money amount, LocalDateTime occurredAt);

    /**
     * 发送消息 (默认主题 {@code scm_main})
     *
     * @param tag            消息标签
     * @param messageContent 消息内容对象
     * @param messageClass   消息内容类全限定名
     */
    void sendMessage(String tag, Object messageContent, String messageClass);

    /**
     * 发送退款通过消息
     *
     * @param refund     售后单数据
     * @param occurredAt 业务真实发生时间(退款通过时刻)
     */
    void sendRefundPassMessage(RefundDTO refund, LocalDateTime occurredAt);

    /**
     * 发布发起售后申请事件
     *
     * <p>语义 = 该供应商「进行中售后单」+1(一单一消息)。不承载收件人概念, 订阅方按 supplierId 归集</p>
     *
     * @param refundId   售后单主键
     * @param orderId    订单主键(取 {@code refund.spuOrderId}, 值同交易单 id)
     * @param supplierId 归属供应商账号(取自 refund.supplier_id)
     * @param occurredAt 售后申请时刻(业务真实发生时间)
     */
    void publishRefundApply(Long refundId, Long orderId, Long supplierId, LocalDateTime occurredAt);

    /**
     * 发布售后结束事件
     *
     * <p>语义 = 该供应商「进行中售后单」-1。**只在售后单进入终态时调用**(已完成/已拒绝/已关闭);
     * 中间态(待审核/待退货/退款中)不得调用, 否则口径会提前扣减</p>
     *
     * @param refundId    售后单主键
     * @param orderId     订单主键(取 {@code refund.spuOrderId}, 值同交易单 id)
     * @param supplierId  归属供应商账号(取自 refund.supplier_id)
     * @param refundState 终态 code({@code RefundEnum.State}: 10/-2/-4), 供排查用
     * @param occurredAt  进入终态时刻(业务真实发生时间)
     */
    void publishRefundFinish(Long refundId, Long orderId, Long supplierId, Integer refundState,
                             LocalDateTime occurredAt);

    /**
     * 唤醒分润延迟消息
     * @param skuOrderId sku订单维度
     */
    void wakeUpEarningMessage(Long skuOrderId);

    void sendOrderNewRecordEvent(List<OrderVO> orderList, OrderEnum.State beforeOrderState, OrderEnum.State afterOrderState, Long operatorId, AccountEnum.Identity operatorRoleId);

    void sendRefundOperationRecord(RefundDTO refundVO, RefundEnum.State from, RefundEnum.State to, RefundEnum.RefundOperateTypeEnum refundOperateTypeEnum);

    /**
     * 订单过期关闭
     */
    void orderExpireClose(String orderNo);

    /**
     * 发布订单状态变更业务事件
     *
     * <p>无条件发布 不做订单类型过滤: 由订阅方自行判定是否关心。原
     * {@code OrderRepository.orderStateNotify} 直接发 openapi 专用通知信封, 已废弃</p>
     *
     * @param orderType    订单类型
     * @param channelId    下单主体账户ID
     * @param outOrderNo   外部订单号
     * @param sourceState  变更前状态
     * @param newState     变更后状态
     */
    void publishOrderState(OrderEnum.OrderType orderType, Long channelId, String outOrderNo, OrderEnum.State sourceState, OrderEnum.State newState);

    /**
     * 发布 SKU 行状态变更业务事件（每行一条）
     *
     * <p>退款通过等导致 SKU 行状态迁移时投递; 无条件发布, 由订阅方自行判定是否关心。
     * 当前无消费者, 属预留事件</p>
     *
     * @param skuOrderNo  SKU 订单号
     * @param orderNo     交易单号
     * @param outOrderNo  外部订单号
     * @param channelId   下单主体账户ID
     * @param supplierId  归属供应商账户ID
     * @param orderType   订单类型
     * @param sourceState 变更前状态
     * @param newState    变更后状态
     */
    void publishSkuOrderState(String skuOrderNo, String orderNo, String outOrderNo, Long channelId,
                              Long supplierId, OrderEnum.OrderType orderType,
                              OrderEnum.State sourceState, OrderEnum.State newState);

    /**
     * 发布售后单状态变更业务事件
     *
     * <p>无条件发布 不做订单类型过滤: 由订阅方自行判定是否关心</p>
     *
     * @param orderType   订单类型
     * @param channelId   下单主体账户ID
     * @param refundId    售后单ID
     * @param sourceState 变更前状态
     * @param newState    变更后状态
     */
    void publishRefundState(OrderEnum.OrderType orderType, Long channelId, Long refundId, RefundEnum.State sourceState, RefundEnum.State newState);

    /**
     * 发布订单发货业务事件
     * @param orderVO
     * @param deliverCommand
     */
    void orderDelivery(OrderVO orderVO, DeliverCommand deliverCommand);

    /**
     * 发布订单商品售出事件
     *
     * <p>订单全部支付成功后的唯一投递入口: 整单一条消息(订单头 + 全部 SKU 行), 只做投影不做筛选或聚合,
     * 订阅方按需取维度自行归集(商品维/供应商维/渠道维均可还原)。也承载"该供应商本月供货订单 +1"
     * 的口径 —— 订阅方按负载里的 supplierId 去重即一单一次</p>
     *
     * @param orderRes   订单聚合(交易单 + SKU 订单行, 取自支付成功上下文)
     * @param occurredAt 订单支付成功时刻(业务真实发生时间)
     */
    void publishOrderGoodsSold(OrderRes orderRes, LocalDateTime occurredAt);

    /**
     * 发布供货发货完成事件(单个供应商)
     *
     * <p>与 {@link #publishOrderGoodsSold} 的"供货订单"口径同粒度("订单 × 供应商")的 -1 事件。调用方需自行确认
     * 该供应商在该订单已无待发货行；「清零判定」通常直接用
     * {@link #publishSupplyDeliveredIfCleared} 更省事</p>
     *
     * @param orderId    订单主键
     * @param supplierId 归属供应商账号(取自 sku_order.supplier_id)
     * @param occurredAt 业务真实发生时间(发货完成时刻 / 退款通过时刻)
     */
    void publishSupplyOrderDelivered(Long orderId, Long supplierId, LocalDateTime occurredAt);

    /**
     * 发布供货商品退款事件
     *
     * <p>退款通过后按 SPU 聚合退款明细并投递(语义 = 该供应商该商品销量/销售额 -)。
     * 只在售后成立(退款通过)时调用; 审核中/待退货不投</p>
     *
     * @param refund     售后单(含 supplierId 与明细 item[] 的 spuId/count/supplierAmount)
     * @param occurredAt 业务真实发生时间(退款通过时刻)
     */
    void publishSupplyGoodsSoldRefund(RefundDTO refund, LocalDateTime occurredAt);

    /**
     * 供货发货清零投递(生产端投影)
     *
     * <p>「等待发货」的 -1 侧: 该订单在这些供应商下**已无待发货 SKU 行**时, 逐供应商投
     * {@link #publishSupplyOrderDelivered}(与 {@code order:goods:sold} 的"供货订单 +1"同粒度: 订单 × 供应商)。
     * 平台发货完成与未发货行被退款关闭两处共用同一入口, "是否已清零"的判定只有一份; 清零判定内部
     * 只读 sku_order 状态, 调用方无需为跨领域做任何反查</p>
     *
     * @param orderId              订单主键
     * @param orderNo              交易单号
     * @param candidateSupplierIds 本次动作涉及的供应商(本次发货完成的 SKU 行 / 被退款关闭的 SKU 行)
     * @param occurredAt           业务真实发生时间, 为 null 时取当前时间
     */
    void publishSupplyDeliveredIfCleared(Long orderId, String orderNo, Collection<Long> candidateSupplierIds,
                                        LocalDateTime occurredAt);

    /**
     * 发布结算完成事件
     *
     * <p>按供应商生成结算单后逐条投递: 语义 = 该供应商本月结算金额 +结算金额,
     * 订阅方按需累加/换算</p>
     *
     * @param settleRecordId 结算单主键
     * @param supplierId     归属供应商账号
     * @param settleAmount   结算金额
     * @param occurredAt     业务真实发生时间(结算单生成时刻)
     */
    void publishSettleDone(Long settleRecordId, Long supplierId, Money settleAmount, LocalDateTime occurredAt);
}
