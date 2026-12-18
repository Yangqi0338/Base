package com.newzkl.platform.base.biz.order.domain.adapt.api;

import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.event.LogisticsSignedEvent;
import com.newzkl.platform.base.biz.order.model.req.DeliverCommand;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 本地消息出站端口
 *
 * @author KC
 */
public interface LocalMessageApi {

    /**
     * 发布会员订单正式提交事件
     *
     * <p>语义 = 会员正式单「订单数」+1, 仅增不减。订单状态为 NEW(**非已支付**),
     * 仅在会员订单正式落库后由 {@code CommitOrderImpl#commitMemberPrePayOrder} 调用。</p>
     *
     * @param order      已保存的交易单
     * @param occurredAt 正式提交时刻(业务真实发生时间)
     */
    void publishOrderCreated(OrderRes order, LocalDateTime occurredAt);

    /**
     * 发送消息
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
     * <p>无条件发布 不做订单类型过滤: 由订阅方自行判定是否关心</p>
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
     * 发布售后单创建与状态变更业务事件
     *
     * <p>创建成功后 sourceState 为空; 无条件发布, 不做订单类型过滤, 由订阅方自行判定是否关心</p>
     *
     * @param refund      售后单
     * @param sourceState 变更前状态, 创建时为空
     * @param newState    当前状态
     */
    void publishRefundState(RefundDTO refund, RefundEnum.State sourceState, RefundEnum.State newState);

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
     * 发布结算完成事件
     *
     * <p>按供应商生成结算单后逐条投递: 语义 = 该供应商本月结算金额 +结算金额,
     * 订阅方按需累加/换算</p>
     *
     * @param settleRecordId 结算单主键
     * @param supplierId     归属供应商账号
     * @param settleAmount   结算单应结毛额(单头权威值, 一张结算单一条消息)
     * @param depositAmount  保证金抽成金额; 实际入账 = settleAmount - depositAmount
     * @param occurredAt     实际入账时间
     * @param storeIds       涉及门店id列表(生产端按结算行关联交易单去重得出, 可为空列表)
     */
    void publishSettleDone(Long settleRecordId, Long supplierId, Money settleAmount, Money depositAmount,
                           LocalDateTime occurredAt, List<Long> storeIds);

    /**
     * 发布订单全部发货完成事件
     *
     * <p>仅当订单全部有效 SKU 发货完成、主单进入待收货时发布; 部分发货不发布。
     * 负载自包含订单与供应商, 供订阅方按发货时间统计供货订单</p>
     *
     * @param orderId    交易单主键
     * @param orderNo    交易单号
     * @param supplierId 归属供应商账号
     * @param storeId    订单归属门店
     * @param occurredAt 全部发货完成时间
     * @param channelId  归属渠道商账号
     */
    void publishOrderDelivered(Long orderId, String orderNo, Long supplierId, Long storeId, LocalDateTime occurredAt,
                               Long channelId);

    /**
     * 发布物流签收事件
     *
     * <p>定时任务扫描物流已签收的发货单后逐包裹发布: 一个运单号一条消息。
     * 重复投递由订阅侧按运单号幂等兜底, 投递成功但后续标记失败时下轮会重发</p>
     *
     * @param event 物流签收事件负载(交易单归属 + 包裹信息 + 签收时间)
     */
    void publishOrderSigned(LogisticsSignedEvent event);

    void memberDirectPayWithChannel(OrderRes orderRes, Money payAmount);
}
