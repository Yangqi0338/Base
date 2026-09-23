package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderStateRecordRPC;
import com.newzkl.platform.base.biz.order.facade.model.order.RefundOperationRecordRPC;
import com.newzkl.platform.base.biz.order.infrastructure.dao.order.SkuOrderDAO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.SkuOrderDO;
import com.newzkl.platform.base.biz.order.model.dto.OrderAgg;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuCountDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.order.model.event.*;
import com.newzkl.platform.base.biz.order.model.req.DeliverCommand;
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.support.api.order.RefundPassEvent;
import com.newzkl.platform.base.biz.order.model.vo.OrderVO;
import com.newzkl.platform.base.biz.order.model.vo.RefundItemVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * {@code LocalMessageApi} 的基础设施实现
 *
 * <p>发送类方法直接经 {@code MQUtil} 投递(内部落本地消息表 + MQ), 唤醒类方法经
 * {@code LocalMessageRepository} 翻转 outKey 可消费标识。对等旧
 * {@code @DubboReference ILocalMessageFacade}: 单体现态同上下文, 端口注入即可,
 * 拆服务时改为远程 consumer, 上层零改动。</p>
 *
 * @author KC
 */
@Slf4j
@Component("orderLocalMessageApi")
@RequiredArgsConstructor
public class LocalMessageApiImpl implements LocalMessageApi {

    /** SKU 订单(清零判定只读 sku_order 状态, 调用方无需跨领域反查) */
    private final SkuOrderDAO skuOrderDAO;

    /** 市场关系出站端口: 售出事件携带商品归属市场快照 */
    private final MarketApi marketApi;

    @Override
    public void publishOrderCreated(Long orderId, BigDecimal amount, LocalDateTime occurredAt) {
        MQUtil.send(MQ.Tag.ORDER_CREATE, new OrderCreateEvent(orderId, amount, occurredAt));
        log.info("订单创建(下单)事件已投递 tag={} orderId={} amount={} occurredAt={}",
                MQ.Tag.ORDER_CREATE, orderId, amount, occurredAt);
    }

    @Override
    public void sendMessage(String tag, Object messageContent, String messageClass) {
        MQUtil.send(tag, messageContent);
    }

    @Override
    public void sendRefundPassMessage(RefundDTO refund, LocalDateTime occurredAt) {
        RefundPassEvent refundPassEvent = TransferUtils.transfer(refund, RefundPassEvent.class);
        // RefundDTO 关联键已改 String orderNo, 与事件的 Long orderId 不同名故不会自动映射;
        // 下游 BI 事实表(FactRefundDO/FactOrderDO/FactPaymentDO)统一按订单主键 Long 建外键,
        // 层折叠后 spuOrderId 即 order 主键(RefundDTO:228 setSpuOrderId(orderVO.getId())), 直接取用
        refundPassEvent.setOrderNo(refund.getOrderNo());
        // 业务真实发生时间(BI 宽表 eventTime 口径): RefundDTO 无同名属性, 需手动透传
        refundPassEvent.setOccurredAt(occurredAt);
        MQUtil.send(MQ.Tag.REFUND_PASS, refundPassEvent);
    }

    @Override
    public void publishRefundApply(Long refundId, Long orderId, Long supplierId, LocalDateTime occurredAt) {
        // 业务时刻由调用方(售后申请流程)提供, 本层不再打戳: 日归档按业务时间路由
        MQUtil.send(MQ.Tag.ORDER_REFUND_APPLY, new RefundApplyEvent(refundId, orderId, supplierId, occurredAt));
        log.info("发起售后申请事件已投递 tag={} refundId={} orderId={} supplierId={}",
                MQ.Tag.ORDER_REFUND_APPLY, refundId, orderId, supplierId);
    }

    @Override
    public void publishRefundFinish(Long refundId, Long orderId, Long supplierId, Integer refundState,
                                    LocalDateTime occurredAt) {
        MQUtil.send(MQ.Tag.ORDER_REFUND_FINISH,
                new RefundFinishEvent(refundId, orderId, supplierId, refundState, occurredAt));
        log.info("售后结束事件已投递 tag={} refundId={} orderId={} supplierId={} refundState={}",
                MQ.Tag.ORDER_REFUND_FINISH, refundId, orderId, supplierId, refundState);
    }

    @Override
    public void publishOrderGoodsSold(OrderAgg orderAgg, LocalDateTime occurredAt) {
        if (orderAgg == null || orderAgg.getOrder() == null) {
            return;
        }
        // 整单一条消息: 订单头 + 全部 SKU 行(仅投影, 不筛选不聚合), 维度取值交订阅方自行归集
        OrderDTO order = orderAgg.getOrder();
        OrderGoodsSoldEvent event = new OrderGoodsSoldEvent();
        event.setOrderId(order.getId());
        event.setOrderNo(order.getOrderNo());
        event.setChannelId(order.getChannelId());
        event.setMemberId(order.getMemberId());
        event.setStoreId(order.getStoreId());
        event.setOrderType(order.getOrderType() == null ? null : order.getOrderType().getCode());
        event.setOrderState(order.getOrderState() == null ? null : order.getOrderState().getCode());
        event.setTotalAmountCent(cent(order.getTotalAmount()));
        event.setGoodsAmountCent(cent(order.getGoodsAmount()));
        event.setSupplierAmountCent(cent(order.getSupplierAmount()));
        event.setStoreAmountCent(cent(order.getStoreAmount()));
        event.setServiceAmountCent(cent(order.getServiceAmount()));
        event.setFreightAmountCent(cent(order.getFreightAmount()));
        event.setDiscountAmountCent(cent(order.getDiscountAmount()));
        event.setChannelPayAmountCent(cent(order.getChannelPayAmount()));
        event.setPayAmountCent(cent(order.getPayAmount()));
        event.setPayTime(order.getPayTime());
        event.setOccurredAt(occurredAt != null ? occurredAt : LocalDateTime.now());
        event.setOrderItemList(orderAgg.getSkuOrderList() == null ? null
                : orderAgg.getSkuOrderList().stream().map(LocalMessageApiImpl::toSoldItem).toList());
        fillMarketIds(event.getOrderItemList());
        MQUtil.send(MQ.Tag.ORDER_GOODS_SOLD, event);
        log.info("订单商品售出事件已投递 tag={} orderId={} orderNo={} itemCount={} occurredAt={}",
                MQ.Tag.ORDER_GOODS_SOLD, order.getId(), order.getOrderNo(),
                CollUtil.size(event.getOrderItemList()), event.getOccurredAt());
    }

    /**
     * 给售出行回填商品归属市场快照
     *
     * <p>整单按商品去重后一次反查(而非逐行查询), 再按行分发; 反查异常只告警不阻断 —— 缺市场快照只会少写市场维度, 不影响商品与供货维度</p>
     *
     * @param itemList 售出明细行
     */
    private void fillMarketIds(List<OrderGoodsSoldItem> itemList) {
        if (CollUtil.isEmpty(itemList)) {
            return;
        }
        List<Long> spuIds = itemList.stream()
                .map(OrderGoodsSoldItem::getSpuId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(spuIds)) {
            return;
        }
        try {
            Map<Long, List<Long>> marketIdMap = marketApi.queryMarketIdsBySpuIds(spuIds);
            if (marketIdMap == null || marketIdMap.isEmpty()) {
                return;
            }
            itemList.forEach(item -> item.setMarketIdList(
                    item.getSpuId() == null ? null : marketIdMap.get(item.getSpuId())));
        } catch (Exception e) {
            log.error("订单商品售出事件: 商品归属市场反查失败, 市场维度本次不投递, spuCount={}", spuIds.size(), e);
        }
    }

    /**
     * SKU 订单行 → 售出明细行(金额转分, 枚举转 code; 字段同名者不足以覆盖, 故显式投影)
     */
    private static OrderGoodsSoldItem toSoldItem(SkuOrderDTO skuOrder) {
        OrderGoodsSoldItem item = new OrderGoodsSoldItem();
        item.setSkuOrderId(skuOrder.getId());
        item.setSkuOrderNo(skuOrder.getSkuOrderNo());
        item.setSpuId(skuOrder.getSpuId());
        item.setSkuId(skuOrder.getSkuId());
        item.setStoreSpuId(skuOrder.getStoreSpuId());
        item.setStoreSkuId(skuOrder.getStoreSkuId());
        item.setOutSpuId(skuOrder.getOutSpuId());
        item.setOutSkuId(skuOrder.getOutSkuId());
        item.setSupplierId(skuOrder.getSupplierId());
        item.setStoreId(skuOrder.getStoreId());
        item.setCount(skuOrder.getCount());
        item.setDeliverCount(skuOrder.getDeliverCount());
        item.setRefundingCount(skuOrder.getRefundingCount());
        item.setRefundedCount(skuOrder.getRefundedCount());
        item.setOrderState(skuOrder.getOrderState() == null ? null : skuOrder.getOrderState().getCode());
        item.setSpuChannelType(skuOrder.getSpuChannelType() == null ? null : skuOrder.getSpuChannelType().getCode());
        item.setSpuSaleType(skuOrder.getSpuSaleType());
        item.setSkuSupplierPriceCent(cent(skuOrder.getSkuSupplierPrice()));
        item.setSkuSalePriceCent(cent(skuOrder.getSkuSalePrice()));
        item.setSkuStorePriceCent(cent(skuOrder.getSkuStorePrice()));
        item.setSupplierAmountCent(cent(skuOrder.getSupplierAmount()));
        item.setGoodsAmountCent(cent(skuOrder.getGoodsAmount()));
        item.setStoreAmountCent(cent(skuOrder.getStoreAmount()));
        item.setFreightAmountCent(cent(skuOrder.getFreightAmount()));
        item.setDiscountAmountCent(cent(skuOrder.getDiscountAmount()));
        item.setTotalAmountCent(cent(skuOrder.getTotalAmount()));
        item.setTotalServiceChangeCent(cent(skuOrder.getTotalServiceChange()));
        item.setSpuName(skuOrder.getSpuName());
        item.setSpuImg(skuOrder.getSpuImg());
        item.setSkuName(skuOrder.getSkuName());
        item.setSkuImg(skuOrder.getSkuImg());
        item.setSkuSaleAttribute(skuOrder.getSkuSaleAttribute());
        return item;
    }

    /**
     * 金额对象 → 分(null 安全)
     */
    private static Long cent(Money money) {
        return money == null ? null : money.getCent();
    }

    @Override
    public void publishSupplyGoodsSoldRefund(RefundDTO refund, LocalDateTime occurredAt) {
        if (refund == null || refund.getSupplierId() == null || CollUtil.isEmpty(refund.getItem())) {
            return;
        }
        // 按 SPU 聚合退款明细: 一条 = 该供应商该商品本次退掉的件数与供货额
        Map<Long, long[]> grouped = new LinkedHashMap<>();
        for (RefundItemVO item : refund.getItem()) {
            if (item.getSpuId() == null) {
                continue;
            }
            long[] acc = grouped.computeIfAbsent(item.getSpuId(), key -> new long[2]);
            acc[0] += item.getCount() == null ? 0 : item.getCount();
            acc[1] += item.getSupplierAmount() == null ? 0L : item.getSupplierAmount().getCent();
        }
        LocalDateTime eventTime = occurredAt != null ? occurredAt : LocalDateTime.now();
        grouped.forEach((spuId, acc) -> {
            if (acc[0] == 0 && acc[1] == 0) {
                return;
            }
            // 退款事件的事实单据 = 售后单(RefundDTO.id); orderId 仅售出事件填
            MQUtil.send(MQ.Tag.ORDER_SUPPLY_SOLD_REFUND,
                    new SupplyGoodsSoldEvent(refund.getSupplierId(), spuId, null, refund.getId(),
                            (int) acc[0], acc[1], eventTime));
            log.info("供货商品退款事件已投递 tag={} refundId={} supplierId={} spuId={} count={} salesCent={}",
                    MQ.Tag.ORDER_SUPPLY_SOLD_REFUND, refund.getId(), refund.getSupplierId(), spuId, acc[0], acc[1]);
        });
    }

    @Override
    public void wakeUpEarningMessage(Long skuOrderId) {
        MQUtil.wakeUp(MQ.Tag.SETTLE + skuOrderId);
    }

    @Override
    public void sendOrderNewRecordEvent(List<OrderDTO> orderList, OrderEnum.State beforeOrderState, OrderEnum.State afterOrderState, Long operatorId, AccountEnum.Identity operatorRoleId) {
        orderList.forEach(order -> {
            OrderStateRecordRPC orderStateRecordRPC = new OrderStateRecordRPC();
            orderStateRecordRPC.setOrderNo(order.getOrderNo());
            // SpuOrder 层折叠: spu_order_id 列名保留(归 slug26), 值同 orderId
            orderStateRecordRPC.setSpuOrderId(order.getId());
            orderStateRecordRPC.setBeforeOrderState(beforeOrderState);
            orderStateRecordRPC.setBeforeStateDesc(beforeOrderState.getValue());
            orderStateRecordRPC.setAfterOrderState(afterOrderState);
            orderStateRecordRPC.setAfterStateDesc(afterOrderState.getValue());
            orderStateRecordRPC.setOrdererId(order.getAccountId());
            orderStateRecordRPC.setOperatorId(operatorId);
            orderStateRecordRPC.setOperatorRoleId(operatorRoleId);
            orderStateRecordRPC.setRoleDesc(operatorRoleId.getValue());
            orderStateRecordRPC.setOperateTime(LocalDateTime.now());
            orderStateRecordRPC.setCreateTime(LocalDateTime.now());
            orderStateRecordRPC.setUpdateTime(LocalDateTime.now());
            MQUtil.send(MQ.Tag.ORDER_STATE_RECORD_EVENT,orderStateRecordRPC);
            log.info("订单状态记录消息发送成功，orderStateRecordRPC: {}", orderStateRecordRPC);
        });
    }

    @Override
    public void publishOrderState(OrderEnum.OrderType orderType, Long channelId, String outOrderNo, OrderEnum.State sourceState, OrderEnum.State newState) {
        MQUtil.send(MQ.Tag.ORDER_STATE_EVENT, new OrderStateEvent(outOrderNo, channelId, orderType, sourceState, newState));
    }

    @Override
    public void publishRefundState(OrderEnum.OrderType orderType, Long channelId, Long refundId, RefundEnum.State sourceState, RefundEnum.State newState) {
        MQUtil.send(MQ.Tag.REFUND_STATE_EVENT, new RefundStateEvent(refundId, channelId, orderType, sourceState, newState));
    }

    @Override
    public void orderDelivery(OrderVO orderVO, DeliverCommand deliverCommand) {
        List<SkuCountDTO> skuCountDTOList = TransferUtils.transfers(deliverCommand.getDeliverItemCommandList(), SkuCountDTO.class);
        MQUtil.send(MQ.Tag.ORDER_DELIVERY_EVENT, new OrderDeliveryEvent(orderVO.getOutOrderNo(), orderVO.getChannelId(), orderVO.getOrderType(),
                skuCountDTOList, deliverCommand.getExpressCompanyName(), deliverCommand.getExpressNo()));
    }

    @Override
    public void publishSupplyOrderDelivered(Long orderId, Long supplierId, LocalDateTime occurredAt) {
        // 业务时刻由调用方(发货完成/退款通过流程)提供, 本层不再打戳: 日归档按业务时间路由
        MQUtil.send(MQ.Tag.ORDER_SUPPLY_DELIVERED, new SupplyOrderDeliveredEvent(orderId, supplierId, occurredAt));
        log.info("供货发货完成事件已投递 tag={} orderId={} supplierId={}",
                MQ.Tag.ORDER_SUPPLY_DELIVERED, orderId, supplierId);
    }

    @Override
    public void publishSupplyDeliveredIfCleared(Long orderId, String orderNo, Collection<Long> candidateSupplierIds,
                                               LocalDateTime occurredAt) {
        if (orderId == null || StrUtil.isBlank(orderNo) || CollUtil.isEmpty(candidateSupplierIds)) {
            return;
        }
        // 该订单仍处于"待发货"的 SKU 行: 其供应商还没发完, 不能投清零事件(部分发货不算清零)
        SkuOrderQuery pendingQuery = new SkuOrderQuery();
        pendingQuery.setOrderNo(orderNo);
        pendingQuery.setOrderState(OrderEnum.State.WAIT_DELIVERY);
        Set<Long> pendingSupplierIds = skuOrderDAO.selectList(skuOrderDAO.getLw(pendingQuery)).stream()
                .map(SkuOrderDO::getSupplierId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        LocalDateTime eventTime = occurredAt != null ? occurredAt : LocalDateTime.now();
        for (Long supplierId : new LinkedHashSet<>(candidateSupplierIds)) {
            if (supplierId == null || pendingSupplierIds.contains(supplierId)) {
                continue;
            }
            publishSupplyOrderDelivered(orderId, supplierId, eventTime);
        }
    }

    @Override
    public void publishSettleDone(Long settleRecordId, Long supplierId, Long settleCent, LocalDateTime occurredAt) {
        // 结算时刻由结算流程提供(结算单上的 settleTime), 本层不再打戳
        MQUtil.send(MQ.Tag.ORDER_SETTLE_DONE,
                new SettleDoneEvent(settleRecordId, supplierId, settleCent, occurredAt));
        log.info("结算完成事件已投递 tag={} settleRecordId={} supplierId={} settleCent={}",
                MQ.Tag.ORDER_SETTLE_DONE, settleRecordId, supplierId, settleCent);
    }

    @Override
    public void sendRefundOperationRecord(RefundDTO refund, RefundEnum.State from, RefundEnum.State to, com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum.RefundOperateTypeEnum refundOperateTypeEnum) {
        try {
            String operationContent = refundOperateTypeEnum.getDesc();
            // 1. 组装消息对象（封装所有重复的参数赋值逻辑）
            RefundOperationRecordRPC recordRPC = buildRefundOperationRecordRPC(refund, from, to, operationContent, refundOperateTypeEnum);

            // 2. 发送消息（统一异常处理，避免消息发送失败导致主流程异常）
            MQUtil.send(MQ.Tag.REFUND_OPERATION_RECORD_EVENT, recordRPC);
            log.info("售后操作记录消息发送成功，refundId: {}, operationContent: {}", refund.getId(), operationContent);
        } catch (Exception e) {
            log.error("售后操作记录消息发送失败，refundId: {}", refund.getId(), e);
            // 消息发送失败不抛异常，避免影响主业务流程（可根据业务需求调整）
        }
    }

    /**
     * 构建售后操作记录消息对象（核心封装）
     */
    private RefundOperationRecordRPC buildRefundOperationRecordRPC(RefundDTO refund, RefundEnum.State beforeState,
                                                                   RefundEnum.State afterState, String operationContent, com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum.RefundOperateTypeEnum operationType) {
        RefundOperationRecordRPC recordRPC = new RefundOperationRecordRPC();
        // 基础订单/售后单信息
        recordRPC.setSpuOrderId(refund.getOrderId());
        recordRPC.setRefundId(refund.getId());
        // 操作人信息（封装重复的SecurityUtils调用）
        fillOperatorInfo(recordRPC);
        // 状态信息
        recordRPC.setBeforeState(beforeState);
        recordRPC.setAfterState(afterState);
        recordRPC.setOperationType(operationType);
        // 操作内容
        recordRPC.setOperationContent(operationContent);
        recordRPC.setRefundAmount(refund.getRefundAmount());
        recordRPC.setReason(buildReason(refund));
        return recordRPC;
    }

    /**
     * 填充操作人公共信息（抽离重复逻辑）
     */
    private void fillOperatorInfo(RefundOperationRecordRPC recordRPC) {
        if (ObjectUtil.isNull(SecurityUtils.getAccountId())){
            recordRPC.setOperatorId(0L);
            recordRPC.setOperatorRoleCode(AccountEnum.Identity.PLATFORM);
            recordRPC.setOperatorClient(AccountEnum.Client.ADMIN.getCode());
            recordRPC.setOperatorName("系统");
        }else {
            recordRPC.setOperatorId(SecurityUtils.getAccountId());
            recordRPC.setOperatorRoleCode(SecurityUtils.getIdentity());
            recordRPC.setOperatorClient(SecurityUtils.getClient().name());
            recordRPC.setOperatorName(SecurityUtils.getUsername());
        }
    }

    /**
     * 构建操作原因（统一格式）
     */
    private String buildReason(RefundDTO refund) {
        return refund.getReason() + " : " + refund.getRemark();
    }

    @Override
    public void orderExpireClose(String orderNo) {
        MQUtil.sendDelayed(MQ.Tag.TIME_OUT_CLOSE_ORDER_EVENT, orderNo, MQEnum.DelayTimeLevel.MINUTE_30.getLevel());
    }
}
