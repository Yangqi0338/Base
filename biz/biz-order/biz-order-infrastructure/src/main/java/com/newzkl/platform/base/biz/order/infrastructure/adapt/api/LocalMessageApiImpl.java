package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SpuRpcQuery;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderAggRpcRes;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderIdRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderStateRecordRPC;
import com.newzkl.platform.base.biz.order.facade.model.order.RefundOperationRecordRPC;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuCountDTO;
import com.newzkl.platform.base.biz.order.model.event.*;
import com.newzkl.platform.base.biz.order.model.req.DeliverCommand;
import com.newzkl.platform.base.biz.order.model.support.api.order.RefundPassEvent;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.core.mq.model.enums.MQEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.GoodsPaySuccessEvent;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

/**
 * {@code LocalMessageApi} 的基础设施实现
 *
 * @author KC
 */
@Slf4j
@Component("orderLocalMessageApi")
@RequiredArgsConstructor
public class LocalMessageApiImpl implements LocalMessageApi {

    /** 市场关系出站端口: 售出事件携带商品归属市场快照 */
    private final MarketApi marketApi;

    /** 商品域出站端口: 售出事件携带品牌快照 */
    @RpcReference
    private ISpuFacade spuFacade;

    @Override
    public void publishOrderCreated(OrderRes order, LocalDateTime occurredAt) {
        Money amount = order.getAmount() == null ? null : order.getAmount().getTotalAmount();
        OrderCreateEvent event = new OrderCreateEvent(order.getId(), order.getChannelId(), order.getStoreId(),
                amount, occurredAt);
        MQUtil.send(MQ.Tag.ORDER_CREATE, event);
        log.info("会员订单正式提交事件已投递 tag={} orderId={} amount={} occurredAt={}",
                MQ.Tag.ORDER_CREATE, order.getId(), amount, occurredAt);
    }

    @Override
    public void sendMessage(String tag, Object messageContent, String messageClass) {
        MQUtil.send(tag, messageContent);
    }

    @Override
    public void sendRefundPassMessage(RefundDTO refund, LocalDateTime occurredAt) {
        RefundPassEvent refundPassEvent = TransferUtils.transfer(refund, RefundPassEvent.class);
        // 退款明细显式投影: 嵌套泛型 List 的通用拷贝不可靠, 供应商商品销售退款需要逐明细字段
        if (refund.getItem() != null) {
            refundPassEvent.setItem(refund.getItem().stream().map(item -> {
                RefundPassEvent.Item eventItem = new RefundPassEvent.Item();
                // RefundItemVO 只有 skuOrderNo 字符串, 无数值主键; 退款行按 skuId 退化明细键
                eventItem.setSpuId(item.getSpuId());
                eventItem.setSkuId(item.getSkuId());
                eventItem.setCount(item.getCount());
                eventItem.setSupplierAmount(item.getSupplierAmount());
                return eventItem;
            }).toList());
        }
        // RefundDTO 关联键已改 String orderNo, 与事件的 Long orderId 不同名故不会自动映射;
        // 下游 BI 事实表(FactRefundDO/FactOrderDO/FactPaymentDO)统一按订单主键 Long 建外键,
        // 层折叠后 spuOrderId 即 order 主键(RefundDTO:228 setSpuOrderId(orderVO.getId())), 直接取用
        refundPassEvent.setOrderNo(refund.getOrderNo());
        // 供应商交易/商品销售退款需要原订单主键; RefundDTO 有 orderId 但事件字段不同名, 手动透传
        refundPassEvent.setOrderId(refund.getOrderId());
        // 订单归属门店随退款单快照透传, 事件与 RefundDTO 同名已自动映射, 显式赋值兜底构造路径遗漏
        refundPassEvent.setStoreId(refund.getStoreId());
        refundPassEvent.setVideoId(refund.getVideoId());
        refundPassEvent.setOrderType(refund.getOrderType());
        // 业务真实发生时间(BI 宽表 eventTime 口径): RefundDTO 无同名属性, 需手动透传
        refundPassEvent.setOccurredAt(occurredAt);
        MQUtil.send(MQ.Tag.ORDER_REFUND_SUCCESS, refundPassEvent);
    }

    @Override
    public void publishOrderGoodsSold(OrderRes orderRes, LocalDateTime occurredAt) {
        if (orderRes == null) {
            return;
        }
        // 整单一条消息: 订单头 + 全部 SKU 行(仅投影, 不筛选不聚合), 维度取值交订阅方自行归集
        OrderGoodsSoldEvent event = new OrderGoodsSoldEvent();
        event.setOrderId(orderRes.getId());
        event.setOrderNo(orderRes.getOrderNo());
        event.setChannelId(orderRes.getChannelId());
        event.setVideoId(orderRes.getVideoId());
        event.setMemberId(orderRes.getMemberId());
        event.setStoreId(orderRes.getStoreId());
        event.setOrderType(orderRes.getOrderType());
        event.setOrderState(orderRes.getOrderState());
        OrderAmountVO orderAmount = orderRes.getAmount();
        event.setTotalAmount(orderAmount.getTotalAmount());
        event.setGoodsAmount(orderAmount.getGoodsAmount());
        event.setSupplierAmount(orderAmount.getSupplierAmount());
        event.setStoreAmount(orderAmount.getStoreAmount());
        event.setServiceAmount(orderAmount.getServiceAmount());
        event.setFreightAmount(orderAmount.getFreightAmount());
        event.setDiscountAmount(orderAmount.getDiscountAmount());
        event.setChannelPayAmount(orderAmount.getChannelPayAmount());
        event.setPayAmount(orderAmount.getPayAmount());
        event.setPayTime(orderRes.getPayTime());
        event.setBizType(orderRes.getBizType());
        event.setBizParam(orderRes.getBizParam());
        event.setOccurredAt(occurredAt != null ? occurredAt : LocalDateTime.now());
        event.setOrderItemList(orderRes.getSkuOrderList().stream().map(LocalMessageApiImpl::toSoldItem).toList());
        fillMarketIds(event.getOrderItemList());
        fillBrandIds(event.getOrderItemList());
        MQUtil.send(MQ.Tag.ORDER_PAY_SUCCESS, event);
        log.info("订单支付成功事件已投递 tag={} orderId={} orderNo={} itemCount={} occurredAt={}",
                MQ.Tag.ORDER_PAY_SUCCESS, orderRes.getId(), orderRes.getOrderNo(),
                CollUtil.size(event.getOrderItemList()), event.getOccurredAt());
    }

    /**
     * 回填商品品牌快照
     *
     * <p>整单按 SPU 去重后一次反查; 反查失败只告警, 品牌维度缺失不影响交易/销量口径</p>
     */
    private void fillBrandIds(List<OrderGoodsSoldItem> itemList) {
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
            SpuRpcQuery query = new SpuRpcQuery();
            query.setIdList(spuIds);
            query.resetQueryList();
            Map<Long, Long> brandIdMap = new HashMap<>();
            for (ApiSpuVO spu : spuFacade.spuPage(query).getRecords()) {
                if (spu.getId() != null) {
                    brandIdMap.put(spu.getId(), spu.getBrandId());
                }
            }
            itemList.forEach(item -> item.setBrandId(
                    item.getSpuId() == null ? null : brandIdMap.get(item.getSpuId())));
        } catch (Exception e) {
            log.error("订单支付成功事件: 商品品牌反查失败, 本次不携带品牌快照, spuCount={}", spuIds.size(), e);
        }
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
     * SKU 订单行 → 售出明细行(枚举转 code; 字段同名者不足以覆盖, 故显式投影)
     */
    private static OrderGoodsSoldItem toSoldItem(SkuOrderVO skuOrder) {
        OrderGoodsSoldItem item = new OrderGoodsSoldItem();
        item.setSkuOrderId(skuOrder.getId());
        item.setSkuOrderNo(skuOrder.getSkuOrderNo());
        item.setSpuId(skuOrder.getSpuId());
        item.setSkuId(skuOrder.getSkuId());
        item.setStoreSpuId(skuOrder.getStoreSpuId());
        item.setStoreSkuId(skuOrder.getStoreSkuId());
        OrderSkuInfo skuInfo = skuOrder.getSkuInfo();
        OrderSpuInfo spuInfo = skuOrder.getSpuInfo();
        OrderAmountVO amount = skuOrder.getAmount();
        item.setOutSpuId(spuInfo.getOutId());
        item.setOutSkuId(skuInfo.getOutId());
        // SKU 行的 supplierId 在持久层回查后可能为空, 以成交时 SPU 快照的供应商归属兜底
        item.setSupplierId(skuOrder.getSupplierId() != null
                ? skuOrder.getSupplierId() : spuInfo.getSupplierId());
        item.setStoreId(skuOrder.getStoreId());
        item.setCount(skuOrder.getCount());
        item.setDeliverCount(skuOrder.getDeliverCount());
        item.setRefundingCount(skuOrder.getRefundingCount());
        item.setRefundedCount(skuOrder.getRefundedCount());
        item.setOrderState(skuOrder.getOrderState());
        item.setSpuChannelType(spuInfo.getChannelType());
        item.setSkuSupplierPrice(skuInfo.getSupplierPrice());
        item.setSkuSalePrice(skuInfo.getSalePrice());
        item.setSkuStorePrice(skuInfo.getStorePrice());
        item.setSupplierAmount(amount.getSupplierAmount());
        item.setGoodsAmount(amount.getGoodsAmount());
        item.setStoreAmount(amount.getStoreAmount());
        item.setFreightAmount(amount.getFreightAmount());
        item.setDiscountAmount(amount.getDiscountAmount());
        item.setTotalAmount(amount.getTotalAmount());
        item.setTotalServiceChange(amount.getServiceAmount());
        item.setSpuName(spuInfo.getName());
        item.setSpuImg(spuInfo.getImg());
        item.setSkuName(skuInfo.getName());
        item.setSkuImg(skuInfo.getImg());
        item.setSkuSaleAttribute(skuInfo.getSaleAttribute());
        return item;
    }

    @Override
    public void wakeUpEarningMessage(Long skuOrderId) {
        MQUtil.wakeUp(MQ.Tag.SETTLE + skuOrderId);
    }

    @Override
    public void sendOrderNewRecordEvent(List<OrderVO> orderList, OrderEnum.State beforeOrderState, OrderEnum.State afterOrderState, Long operatorId, AccountEnum.Identity operatorRoleId) {
        orderList.forEach(order -> {
            OrderStateRecordRPC orderStateRecordRPC = new OrderStateRecordRPC();
            orderStateRecordRPC.setOrderNo(order.getOrderNo());
            orderStateRecordRPC.setOrderId(order.getId());
            orderStateRecordRPC.setBeforeOrderState(beforeOrderState);
            orderStateRecordRPC.setBeforeStateDesc(beforeOrderState.getValue());
            orderStateRecordRPC.setAfterOrderState(afterOrderState);
            orderStateRecordRPC.setAfterStateDesc(afterOrderState.getValue());
            orderStateRecordRPC.setOrdererId(order.getMemberId());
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
    public void publishSkuOrderState(String skuOrderNo, String orderNo, String outOrderNo, Long channelId,
                                     Long supplierId, OrderEnum.OrderType orderType,
                                     OrderEnum.State sourceState, OrderEnum.State newState) {
        MQUtil.send(MQ.Tag.ORDER_SKU_STATE_EVENT, new SkuOrderStateEvent(skuOrderNo, orderNo, outOrderNo,
                channelId, supplierId, orderType, sourceState, newState));
    }

    @Override
    public void publishRefundState(RefundDTO refund, RefundEnum.State sourceState, RefundEnum.State newState) {
        List<Long> spuIds = CollUtil.isEmpty(refund.getItem()) ? List.of() : refund.getItem().stream()
                .filter(item -> item != null && item.getSpuId() != null)
                .map(RefundItemVO::getSpuId)
                .distinct()
                .toList();
        MQUtil.send(MQ.Tag.REFUND_STATE_EVENT, new RefundStateEvent(refund.getId(), refund.getOrderId(),
                refund.getOrderNo(), refund.getChannelId(), refund.getOrderType(), sourceState, newState,
                spuIds, LocalDateTime.now()));
    }

    @Override
    public void orderDelivery(OrderVO orderVO, DeliverCommand deliverCommand) {
        List<SkuCountDTO> skuCountDTOList = TransferUtils.transfers(deliverCommand.getDeliverItemCommandList(), SkuCountDTO.class);
        MQUtil.send(MQ.Tag.ORDER_DELIVERY_EVENT, new OrderDeliveryEvent(orderVO.getOutOrderNo(), orderVO.getChannelId(), orderVO.getOrderType(),
                skuCountDTOList, deliverCommand.getExpressCompanyName(), deliverCommand.getExpressNo()));
    }

    @Override
    public void publishSettleDone(Long settleRecordId, Long supplierId, Money settleAmount, Money depositAmount,
                                  LocalDateTime occurredAt, List<Long> storeIds) {
        SettleDoneEvent event = new SettleDoneEvent(settleRecordId, supplierId, settleAmount, depositAmount,
                occurredAt, storeIds);
        MQUtil.send(MQ.Tag.ORDER_SETTLE_DONE, event);
        log.info("结算入账事件已投递 tag={} settleRecordId={} supplierId={} settleAmount={} depositAmount={}",
                MQ.Tag.ORDER_SETTLE_DONE, settleRecordId, supplierId, settleAmount, depositAmount);
    }

    @Override
    public void publishOrderDelivered(Long orderId, String orderNo, Long supplierId, Long storeId,
                                      LocalDateTime occurredAt, Long channelId) {
        MQUtil.send(MQ.Tag.ORDER_DELIVERY_DONE,
                new OrderDeliveryDoneEvent(orderId, orderNo, supplierId, storeId, occurredAt, channelId));
        log.info("订单全部发货完成事件已投递 tag={} orderId={} supplierId={}",
                MQ.Tag.ORDER_DELIVERY_DONE, orderId, supplierId);
    }

    @Override
    public void publishOrderSigned(LogisticsSignedEvent event) {
        MQUtil.send(MQ.Tag.ORDER_LOGISTICS_SIGNED, event);
        log.info("订单物流签收事件已投递 tag={} orderNo={} expressNo={} signedAt={}",
                MQ.Tag.ORDER_LOGISTICS_SIGNED, event.getOrderNo(), event.getExpressNo(), event.getSignedAt());
    }

    @Override
    public void memberDirectPayWithChannel(OrderRes orderRes, Money amount) {
        Long orderId = orderRes.getId();
        GoodsPaySuccessEvent event = new GoodsPaySuccessEvent();
        event.setOrderId(orderId);
        event.setAmount(amount);
        event.setChannelId(orderRes.getChannelId());
        event.setOccurredAt(LocalDateTime.now());
        event.setStoreId(orderRes.getStoreId());
        event.setSkuOrderList(TransferUtils.transfers(orderRes.getSkuOrderList(), SkuOrderMessageVO.class));
        MQUtil.send(MQ.Tag.GOODS_ORDER_PAY_SUCCESS, event);
    }

    @Override
    public void sendRefundOperationRecord(RefundDTO refund, RefundEnum.State from, RefundEnum.State to, RefundEnum.RefundOperateTypeEnum refundOperateTypeEnum) {
        try {
            String operationContent = refundOperateTypeEnum.getValue();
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
                                                                   RefundEnum.State afterState, String operationContent, RefundEnum.RefundOperateTypeEnum operationType) {
        RefundOperationRecordRPC recordRPC = new RefundOperationRecordRPC();
        // 基础订单/售后单信息
        recordRPC.setOrderId(refund.getOrderId());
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
        // 必须投递对象而非裸字符串: MQUtil 仅对非 String 内容推断 messageClass,
        // 且消费端按 JSON 对象反序列化, 裸字符串会导致 local_message.message_class 为空且消费解析失败
        MQUtil.sendDelayed(MQ.Tag.TIME_OUT_CLOSE_ORDER_EVENT, new OrderExpireCloseEvent(orderNo),
                MQEnum.DelayTimeLevel.MINUTE_1.getLevel());
    }
}
