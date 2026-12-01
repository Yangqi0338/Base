package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.biz.order.domain.service.OrderTagDomain;
import org.springframework.beans.factory.annotation.Autowired;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.adapt.api.*;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.freight.FreightDomain;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.domain.statemachine.OrderStateMachine;
import com.newzkl.platform.base.biz.order.model.dto.*;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciOrderActivityDTO;
import com.newzkl.platform.base.biz.order.model.enums.OrderTypeEnum;
import com.newzkl.platform.base.biz.order.model.event.LogisticsSignedEvent;
import com.newzkl.platform.base.biz.order.model.pallet.FreightCalcCommand;
import com.newzkl.platform.base.biz.order.model.req.*;
import com.newzkl.platform.base.biz.order.model.req.query.DeliverQuery;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.OrderStateRecordQuery;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.res.*;
import com.newzkl.platform.base.biz.order.model.support.api.StoreRPCVO;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.core.logistics.LogisticsMethod;
import com.newzkl.platform.base.common.core.logistics.LogisticsTrack;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.facade.*;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.DeliverErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.OrderErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.baomidou.mybatisplus.extension.ddl.DdlScriptErrorHandler.PrintlnLogErrorHandler.log;

/**
 * @author KC
 * 
 * @date
 */
@Service
@RequiredArgsConstructor
public class OrderDomainImpl implements OrderDomain {

    private final OrderRepository orderRepository;
    private final RefundRepository refundRepository;
    private final ChannelApi channelApi;
    private final SupplierApi supplierApi;
    private final LocalMessageApi localMessageApi;
    private final GoodsApi goodsApi;
    private final PayApi balancePayApi;
    private final FreightDomain freightDomain;
    private final SettleDomain settleDomain;
    private final PurseApi purseApi;
    private final CciActivityApi cciActivityApi;
    @Autowired
    private OrderTagDomain orderTagDomain;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void orderAggCreate(OrderRes orderRes) {
        orderTagDomain.capture(orderRes);
        saveOrderAgg(orderRes);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void orderAggSave(OrderRes orderRes) {
        saveOrderAgg(orderRes);
    }

    private void saveOrderAgg(OrderRes orderRes) {
        try {
            orderRepository.orderSave(deriveOrderCategory(TransferUtils.transfer(orderRes, OrderDTO.class)));
            orderRepository.skuOrderSave(TransferUtils.transfers(orderRes.getSkuOrderList(), SkuOrderDTO.class));
        } catch (DuplicateKeyException e) {
            log.error("订单持久化异常:", e);
            ThrowsException.exception(BaseErrorCode.EXIST_DATA, "订单");
        }
    }

    /**
     * 推导订单类型扩展列
     *
     * <p>按 ext_column2 (活动ID) 推导 ext_column1: 有活动为 2 (CCI活动单), 否则 1 (普通单);
     * 仅落库 DTO 侧推导, 订单表活动数据本体归活动订单关联表</p>
     *
     * @param orderDTO 订单落库 DTO (extColumn2 已随聚合透传)
     * @return 落库 DTO (extColumn1 已置)
     */
    private OrderDTO deriveOrderCategory(OrderDTO orderDTO) {
        boolean activityOrder = orderDTO.getExtColumn2() != null;
        orderDTO.setExtColumn1(activityOrder ? 2 : 1);
        return orderDTO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendOrder(List<String> orderNoList) {
        if (ObjectUtil.isEmpty(orderNoList)) {
            return;
        }
        //批量修改订单状态
        orderRepository.batchUpdateOrderState(orderNoList, OrderEnum.State.SENDING, OrderEnum.State.WAIT_DELIVER, null);
        orderRepository.batchUpdateSkuOrderState(orderNoList, OrderEnum.State.SENDING, OrderEnum.State.WAIT_DELIVER);

        orderNoList.forEach(orderNo -> {
            OrderRes orderRes = orderAggVO(orderNo);
            localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(orderRes), OrderEnum.State.SENDING, OrderEnum.State.WAIT_DELIVER, AccountEnum.Identity.PLATFORM.getCode(), AccountEnum.Identity.PLATFORM);
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DeliverRes deliverCreate(DeliverCommand deliverCommand) {
        // 快递公司名归一到编码表官方名称: deliverCreate / fullDeliver / splitDeliver 三条入口都过这里,
        // 落库前拦住简称与别名, 否则 orderTrack 只能靠单号识别兜底, 识别不出整条轨迹就查不到
        deliverCommand.setExpressCompanyName(LogisticsMethod.normalizeCompanyName(deliverCommand.getExpressCompanyName()));
        String orderNo = deliverCommand.getOrderNo();
        OrderQuery query = new OrderQuery();
        query.setOrderNo(orderNo);
        OrderDTO order = orderRepository.order(query);
        if(order.getShipVO() != null){
            deliverCommand.setExpressMobile(order.getShipVO().getShipPhone());
        }
        DeliverRes deliverRes = new DeliverRes();
        //订单检查
        ThrowsException.isTrue(OrderEnum.State.WAIT_DELIVER != order.getOrderState(), DeliverErrorCode.ORDER_STATE_CANNOT, orderNo);
        assertNoRefundingOrder(orderNo, DeliverErrorCode.ORDER_REFUNDING);

        //已发货信息查询
        List<AlreadyDeliverRes> alreadyDeliverResList;
        Map<Long, AlreadyDeliverRes> alreadyDeliverResMap;
        List<SkuOrderDTO> skuOrderDTOList;
        if(ObjectUtil.isEmpty(deliverCommand.getDeliverItemCommandList())){
            //整单发货, 订单发货信息查询. 发货参数赋值为指定发货参数
            // 查询时排除CLOSE状态SKU, 避免给已关闭SKU发货
            SkuOrderQuery tempQuery = new SkuOrderQuery();
            tempQuery.setOrderNo(orderNo);
            tempQuery.setOrderStateList(List.of(
                OrderEnum.State.WAIT_RECEIVE,
                OrderEnum.State.DOWN_RECEIVE,
                OrderEnum.State.WAIT_DELIVER
            ));
            skuOrderDTOList = orderRepository.skuOrderList(tempQuery).getRecords();
            alreadyDeliverResList = skuOrderDTOList.stream()
                .map(dto -> TransferUtils.transfer(dto, AlreadyDeliverRes.class)).toList();
            List<DeliverItemCommand> deliverItemList = TransferUtils.transfers(alreadyDeliverResList, alreadyDeliverRes -> {
                DeliverItemCommand deliverItemCommand = new DeliverItemCommand();
                deliverItemCommand.setSkuId(alreadyDeliverRes.getSkuId());
                // 可发量 = 购买数 - 已发 - 售后中 - 已退
                deliverItemCommand.setCount(calculateAvailableCount(alreadyDeliverRes));
                return deliverItemCommand;
            });
            deliverCommand.setDeliverItemCommandList(deliverItemList);
            alreadyDeliverResMap = alreadyDeliverResList.stream().collect(Collectors.toMap(AlreadyDeliverRes::getSkuId, Function.identity()));
        } else {
            //拆单发货
            List<Long> skuIds = deliverCommand.getDeliverItemCommandList().stream().map(DeliverItemCommand::getSkuId).collect(Collectors.toList());
            // 查询时排除CLOSE状态
            SkuOrderQuery tempQuery = new SkuOrderQuery();
            tempQuery.setOrderNo(orderNo);
            tempQuery.setSkuIdList(skuIds);
            tempQuery.setOrderStateList(List.of(
                OrderEnum.State.WAIT_RECEIVE,
                OrderEnum.State.DOWN_RECEIVE,
                OrderEnum.State.WAIT_DELIVER
            ));
            skuOrderDTOList = orderRepository.skuOrderList(tempQuery).getRecords();
            alreadyDeliverResList = skuOrderDTOList.stream()
                .map(dto -> TransferUtils.transfer(dto, AlreadyDeliverRes.class)).toList();
            alreadyDeliverResMap = alreadyDeliverResList.stream().collect(Collectors.toMap(AlreadyDeliverRes::getSkuId, Function.identity()));
        }
        //商品检查
        List<Long> deliverSuccessSkuIdList = new ArrayList<>();
        for (DeliverItemCommand deliverItemCommand : deliverCommand.getDeliverItemCommandList()) {
            AlreadyDeliverRes alreadyDeliverRes = alreadyDeliverResMap.get(deliverItemCommand.getSkuId());
            ThrowsException.isTrue(alreadyDeliverRes == null, BaseErrorCode.PARAM, "不存在的SKU_ID:" + deliverItemCommand.getSkuId());
            int available = calculateAvailableCount(alreadyDeliverRes);
            if (deliverItemCommand.getCount() == null) {
                deliverItemCommand.setCount(available);
            }
            ThrowsException.isTrue(deliverItemCommand.getCount() > available, DeliverErrorCode.DELIVER_OVER, deliverItemCommand.getSkuId());
            if (deliverItemCommand.getCount() == available) {
                deliverSuccessSkuIdList.add(deliverItemCommand.getSkuId());
            }
        }
        // 结算配置前置校验: 缺配置的供应商商品订单在收货节点必然失败, 发货时提前拦截
        checkSupplierSettlementConfig(order, skuOrderDTOList);
        //初始化发货单聚合
        Deliver deliver = new Deliver();
        deliver.init(deliverCommand, orderNo);
        //持久化发货单聚合
        orderRepository.deliverSave(deliver);
        List<DeliverItemVO> deliverItemList = deliver.getItem();
        for (DeliverItemVO deliverItem : deliverItemList) {
            int count = orderRepository.updateSkuDeliverCount(orderNo, deliverItem);
            ThrowsException.isTrue(count != 1, DeliverErrorCode.UPDATE_DELIVER_NUM);
        }
        //状态修改
        if (ObjectUtil.isNotEmpty(deliverSuccessSkuIdList)) {
            //修改已发货完成的SKU订单状态
            List<String> deliverSuccessSkuOrderNoList = orderRepository.querySkuOrderNoList(orderNo, deliverSuccessSkuIdList);
            SkuOrderCommand skuOrderCommand = new SkuOrderCommand();
            skuOrderCommand.setDeliveredTime(DateUtil.toLocalDateTime(new Date()));
            orderRepository.batchUpdateSkuOrderState(deliverSuccessSkuOrderNoList, OrderEnum.State.WAIT_DELIVER, OrderEnum.State.WAIT_RECEIVE, skuOrderCommand);
            //触发订单状态同步
            TripOrderChangeRes changeRes = tripOrderChange(List.of(orderNo), deliverSuccessSkuOrderNoList);
            //主单进入待收货(全部有效 SKU 发货完成)时投递供货统计事件
            publishDeliveryDoneIfFullyDelivered(order, changeRes);
        }
        //返回设置
        deliverRes.setOrderVO(TransferUtils.transfer(order, OrderVO.class));
        return deliverRes;
    }

    /**
     * 主单进入待收货(全部有效 SKU 发货完成)时投递供货统计事件
     *
     * <p>部分发货不投递, 避免供货订单数按发货次数重复计数</p>
     */
    private void publishDeliveryDoneIfFullyDelivered(OrderDTO order, TripOrderChangeRes changeRes) {
        boolean fullyDelivered = changeRes.getOrderStateChange().stream()
                .anyMatch(item -> Objects.equals(order.getId(), item.getOrderId())
                        && OrderEnum.State.WAIT_RECEIVE == item.getNewState());
        if (!fullyDelivered) {
            return;
        }
        if (order.getSupplierId() == null) {
            log.warn("订单全部发货完成但缺少供应商, 发货统计事件跳过: orderNo=" + order.getOrderNo());
            return;
        }
        localMessageApi.publishOrderDelivered(order.getId(), order.getOrderNo(), order.getSupplierId(),
                LocalDateTime.now());
    }

    /**
     * 校验订单不存在售后中记录
     *
     * <p>发货与确认收货属正向履约, 售后未完结时必须停住, 否则正向动作会越过售后状态;
     * 售后完成后订单由状态收敛置为 CLOSE, 不再进入正向流程</p>
     *
     * @param orderNo   交易单号
     * @param errorCode 拦截错误码
     */
    private void assertNoRefundingOrder(String orderNo, ErrorCode errorCode) {
        RefundQuery refundQuery = new RefundQuery();
        refundQuery.setOrderNo(orderNo);
        refundQuery.setRefundStateList(new ArrayList<>(RefundEnum.State.getRefundingStates()));
        ThrowsException.isTrue(refundRepository.countRefund(refundQuery) > 0, errorCode);
    }

    /**
     * 发货前校验供应商结算配置
     *
     * <p>与收货节点同口径: SKU 快照优先, 快照为空回查供应商账期配置, 两者皆空拒绝发货;
     * 仅供应商商品参与校验, 外部供应链商品不受影响</p>
     *
     * @param order 交易单
     * @param skuOrderList 本次发货涉及的 SKU 订单
     */
    private void checkSupplierSettlementConfig(OrderDTO order, List<SkuOrderDTO> skuOrderList) {
        if (ObjectUtil.isEmpty(skuOrderList) || SpuEnum.ChannelType.SELECTION != channelTypeOf(skuOrderList)) {
            return;
        }
        for (SkuOrderDTO skuOrder : skuOrderList) {
            if (skuOrder.getSettleOrderType() != null) {
                continue;
            }
            Long supplierId = skuOrder.getSupplierId() != null ? skuOrder.getSupplierId() : order.getSupplierId();
            ThrowsException.isTrue(supplierId == null || supplierApi.settleOrderType(supplierId) == null, BaseErrorCode.PARAM, "供应商结算配置异常");
        }
    }

    /**
     * 取首个 sku 的 SPU 渠道类型(快照字段; infra 转换对旧行有 DO 列兜底)
     */
    private static SpuEnum.ChannelType channelTypeOf(List<SkuOrderDTO> skuOrders) {
        if (ObjectUtil.isEmpty(skuOrders) || skuOrders.get(0).getSpuInfo() == null) {
            return null;
        }
        return skuOrders.get(0).getSpuInfo().getChannelType();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReceiveSkuOrderRes receiveSkuOrder(String orderNo, List<String> skuOrderNoList) {
        OrderQuery query = new OrderQuery();
        query.setOrderNo(orderNo);
        OrderDTO order = orderRepository.order(query);
        ThrowsException.isTrue(ObjectUtil.isEmpty(order), BaseErrorCode.PARAM, "不存在的订单号:" + orderNo);
        // 防呆B
        if (order.getOrderState() == OrderEnum.State.DOWN_RECEIVE) {
            return new ReceiveSkuOrderRes();
        }
        ThrowsException.isTrue(order.getOrderState() != OrderEnum.State.WAIT_RECEIVE, BaseErrorCode.PARAM, "订单状态非可收货状态:" + orderNo);
        assertNoRefundingOrder(orderNo, OrderErrorCode.RECEIVE_REFUNDING);
        if (ObjectUtil.isEmpty(skuOrderNoList)) {
            // 只查待收货SKU, 排除已关闭SKU (CLOSE状态会导致批更新匹配失败)
            SkuOrderQuery tempQuery = new SkuOrderQuery();
            tempQuery.setOrderNo(order.getOrderNo());
            tempQuery.setOrderStateList(List.of(OrderEnum.State.WAIT_RECEIVE));
            skuOrderNoList = orderRepository.skuOrderList(tempQuery).getRecords()
                .stream().map(SkuOrderDTO::getSkuOrderNo).toList();
        }
        // 1. 收货
        SkuOrderCommand skuOrderCommand = new SkuOrderCommand();
        skuOrderCommand.setReceiveTime(DateUtil.toLocalDateTime(new Date()));
        int editSkuCount = orderRepository.batchUpdateSkuOrderState(skuOrderNoList, OrderEnum.State.WAIT_RECEIVE, OrderEnum.State.DOWN_RECEIVE, skuOrderCommand);
        ThrowsException.isTrue(editSkuCount != skuOrderNoList.size(), BaseErrorCode.PARAM, "存在状态异常的SKU订单");
        // 2. 结算判断
        List<Long> waitSettlementOrderId = new ArrayList<>();
        List<SkuOrderDTO> waitSettlementOrder = new ArrayList<>();
        SkuOrderQuery skuOrderQuery = new SkuOrderQuery();
        skuOrderQuery.setSkuOrderNoList(skuOrderNoList);
        List<SkuOrderDTO> skuOrderVOList = orderRepository.skuOrderList(skuOrderQuery).getRecords();
        if (ObjectUtil.isNotEmpty(skuOrderVOList) && SpuEnum.ChannelType.SELECTION == channelTypeOf(skuOrderVOList)) {
            //准备结算信息
            for (SkuOrderDTO skuOrderVO : skuOrderVOList) {
                // SKU 订单 DO 不映射 supplier_id, 结算前用交易单供应商兜底
                if (skuOrderVO.getSupplierId() == null) {
                    skuOrderVO.setSupplierId(order.getSupplierId());
                }
                SettleEnum.Type settleOrderType = skuOrderVO.getSettleOrderType();
                if (settleOrderType == null) {
                    settleOrderType = supplierApi.settleOrderType(skuOrderVO.getSupplierId());
                }
                ThrowsException.isTrue(settleOrderType == null, BaseErrorCode.PARAM, "供应商结算配置异常");
                if (SettleEnum.Type.RECEIVE == settleOrderType) {
                    // 历史/新单该列都可能为 NULL, 只有显式 YES 才视为已结算发送
                    if (CommonEnum.YesOrNo.YES != skuOrderVO.getSettleSendState()) {
                        waitSettlementOrder.add(skuOrderVO);
                        waitSettlementOrderId.add(skuOrderVO.getId());
                    }
                }
            }
            //修改结算状态
            if (ObjectUtil.isNotEmpty(waitSettlementOrderId)) {
                SkuOrderQuery skuQuery = new SkuOrderQuery();
                skuQuery.setIdList(waitSettlementOrderId);
                SkuOrderDTO sku = new SkuOrderDTO();
                sku.setSettleSendState(CommonEnum.YesOrNo.YES);
                orderRepository.skuOrderSave(sku, skuQuery);
            }
        }
        // 3 触发订单状态同步
        tripOrderChange(List.of(orderNo), skuOrderNoList);
        OrderVO vo = TransferUtils.transfer(order, OrderVO.class);
        if (Objects.isNull(SecurityUtils.getAccountId())){
            localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(vo), vo.getOrderState(),OrderEnum.State.DOWN_RECEIVE, AccountEnum.Identity.PLATFORM.getCode(), AccountEnum.Identity.PLATFORM);
        }else {
            localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(vo), vo.getOrderState(),OrderEnum.State.DOWN_RECEIVE,SecurityUtils.getAccountId(),SecurityUtils.getIdentity());
        }

        return new ReceiveSkuOrderRes(waitSettlementOrderId, TransferUtils.transfers(waitSettlementOrder, SkuOrderVO.class));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CompleteSkuOrderRes completeSkuOrder(String orderNo, List<String> skuOrderNoList) {
        OrderQuery query = new OrderQuery();
        query.setOrderNo(orderNo);
        OrderDTO order = orderRepository.order(query);
        // 1. 完成
        SkuOrderCommand skuOrderCommand = new SkuOrderCommand();
        int editSkuCount = orderRepository.batchUpdateSkuOrderState(skuOrderNoList, OrderEnum.State.DOWN_RECEIVE, OrderEnum.State.SUCCESS, skuOrderCommand);
        // 2. 结算与分润
        List<Long> waitSettlementOrderId = new ArrayList<>();
        List<SkuOrderDTO> waitSettlementOrder = new ArrayList<>();
        SettleEnum.Type settleType = null;
        SkuOrderQuery skuOrderQuery = new SkuOrderQuery();
        skuOrderQuery.setSkuOrderNoList(skuOrderNoList);
        List<SkuOrderDTO> skuOrderVOList = orderRepository.skuOrderList(skuOrderQuery).getRecords();
        if (ObjectUtil.isNotEmpty(skuOrderVOList) && SpuEnum.ChannelType.SELECTION == channelTypeOf(skuOrderVOList)) {
            //准备结算信息
            for (SkuOrderDTO skuOrderVO : skuOrderVOList) {
                // SKU 订单 DO 不映射 supplier_id, 结算前用交易单供应商兜底
                if (skuOrderVO.getSupplierId() == null) {
                    skuOrderVO.setSupplierId(order.getSupplierId());
                }
                SettleEnum.Type settleOrderType = skuOrderVO.getSettleOrderType();
                if (settleOrderType == null) {
                    settleOrderType = supplierApi.settleOrderType(skuOrderVO.getSupplierId());
                }
                ThrowsException.isTrue(settleOrderType == null, BaseErrorCode.PARAM, "供应商结算配置异常");
                settleType = settleOrderType;
                if (SettleEnum.Type.ORDER_SUCCESS == settleOrderType || SettleEnum.Type.COMPLETE_DELAY == settleOrderType) {
                    // 历史/新单该列都可能为 NULL, 只有显式 YES 才视为已结算发送
                    if (CommonEnum.YesOrNo.YES != skuOrderVO.getSettleSendState()) {
                        waitSettlementOrder.add(skuOrderVO);
                        waitSettlementOrderId.add(skuOrderVO.getId());
                    }
                }
                //触发分润
                localMessageApi.wakeUpEarningMessage(skuOrderVO.getId());
            }
            //修改结算状态
            if (ObjectUtil.isNotEmpty(waitSettlementOrderId)) {
                SkuOrderQuery skuQuery = new SkuOrderQuery();
                skuQuery.setIdList(waitSettlementOrderId);
                SkuOrderDTO sku = new SkuOrderDTO();
                sku.setSettleSendState(CommonEnum.YesOrNo.YES);
                orderRepository.skuOrderSave(sku, skuQuery);
            }
        }

        // 将订单收益转到渠道商收益账户 - 仅首次主单到 SUCCESS 且 SKU CAS 成功时入账
        if (editSkuCount > 0 && OrderEnum.State.SUCCESS == order.getOrderState()) {
            ChannelSettleReq settleReq = new ChannelSettleReq();
            settleReq.setAccountId(order.getChannelId());
            settleReq.setOrderId(order.getId());
            settleReq.setSettleAmount(order.getAmount() == null ? null : order.getAmount().getPayAmount());
            settleReq.setJoinSettleOrderNo(order.getOrderNo());
            balancePayApi.channelSettle(settleReq);
        }

        // 3 触发订单状态同步
        tripOrderChange(List.of(orderNo), skuOrderNoList);
        OrderVO vo = TransferUtils.transfer(order, OrderVO.class);
        if (Objects.isNull(SecurityUtils.getAccountId())){
            localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(vo), vo.getOrderState(),OrderEnum.State.SUCCESS, AccountEnum.Identity.PLATFORM.getCode(), AccountEnum.Identity.PLATFORM);
        }else {
            localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(vo), vo.getOrderState(),OrderEnum.State.SUCCESS,SecurityUtils.getAccountId(),SecurityUtils.getIdentity());
        }

        return new CompleteSkuOrderRes(waitSettlementOrderId, waitSettlementOrder, settleType);
    }

    /**
     * 判断订单是否被活动配置禁止取消
     *
     * <p>按活动订单关联表售后限制项判断, 含 NO_CANCEL 即禁止; 普通单(非活动单)无关联记录放行;
     * 插件缺席时端口返回空集, 同普通单放行</p>
     *
     * @param orderRes 订单聚合
     * @return true=活动配置不支持取消订单
     */
    private boolean cciCancelLimited(OrderRes orderRes) {
        // 活动单 (ext_column2 有值) 才查关联记录, 普通单直接放行, 省一次跨域查询
        if (orderRes.getExtColumn2() == null) {
            return false;
        }
        List<CciOrderActivityDTO> relations = cciActivityApi.listOrderActivity(List.of(orderRes.getId()));
        if (relations.isEmpty()) {
            return false;
        }
        List<CciActivityEnum.RefundFlag> refundLimitList = relations.get(0).getRefundLimitList();
        return refundLimitList != null && refundLimitList.contains(CciActivityEnum.RefundFlag.NO_CANCEL);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(String orderNo, String cancelReason) {
        //批量修改订单状态
        OrderRes orderRes = orderAggVO(orderNo);
        ThrowsException.isTrue(Objects.isNull(orderRes) || CollUtil.isEmpty(orderRes.getSkuOrderList()), BaseErrorCode.PARAM, "订单不存在id为：" + orderNo);
        if (orderRes.getOrderState() == OrderEnum.State.CLOSE) {
            return;
        }
        Set<OrderEnum.State> allowModifyStates = OrderEnum.State.getMemberCancelOrderStates();
        ThrowsException.isFalse(allowModifyStates.contains(orderRes.getOrderState()), BaseErrorCode.CUSTOM, "仅能取消未支付的订单！");
        // 活动单叠加校验: 活动配置不支持取消时禁止取消(按订单快照售后限制项判断, 普通单 list 空放行)
        ThrowsException.isTrue(cciCancelLimited(orderRes), BaseErrorCode.CUSTOM, "该订单参与的活动不支持取消");
        OrderExt updateOrderExt = Optional.ofNullable(cancelReason)
                .filter(StrUtil::isNotEmpty)
                .map(reason -> {
                    OrderExt orderExt = Optional.ofNullable(orderRes.getOrderExt()).orElseGet(OrderExt::new);
                    orderExt.setCancelReason(reason);
                    orderExt.setCloseReason("买家主动取消订单");
                    return orderExt;
                })
                .orElse(null);
        batchUpdateOrderState(Collections.singletonList(orderNo), orderRes.getOrderState(), OrderEnum.State.CLOSE, updateOrderExt);

        // 组合支付扣款返还(幂等, 普通支付单无扣款流水静默跳过); 支付时已直接扣减 CCI/余额, 取消需退回
        purseApi.refundComboPay(orderNo);

        localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(orderRes), orderRes.getOrderState(), OrderEnum.State.CLOSE, SecurityUtils.getAccountId(), SecurityUtils.getIdentity());
        // 取消订单不触结算: 待结算容器自发货节点才建, 而取消只能在发货前操作, 此时尚无 settle_order 行可撤
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void channelCancelOrder(String orderNo, String cancelReason) {
        OrderRes orderRes = orderAggVO(orderNo);
        ThrowsException.isTrue(Objects.isNull(orderRes) || CollUtil.isEmpty(orderRes.getSkuOrderList()), BaseErrorCode.PARAM, "订单不存在id为：" + orderNo);
        if (orderRes.getOrderState() == OrderEnum.State.CLOSE) {
            return;
        }
        Set<OrderEnum.State> allowModifyStates = OrderEnum.State.getChannelCancelOrderStates();
        ThrowsException.isFalse(allowModifyStates.contains(orderRes.getOrderState()), BaseErrorCode.CUSTOM, "仅能取消未支付的订单！");
        // 活动单叠加校验: 活动配置不支持取消时禁止取消(与会员侧同口径)
        ThrowsException.isTrue(cciCancelLimited(orderRes), BaseErrorCode.CUSTOM, "该订单参与的活动不支持取消");
        OrderExt updateOrderExt = Optional.ofNullable(cancelReason)
                .filter(StrUtil::isNotEmpty)
                .map(reason -> {
                    OrderExt orderExt = Optional.ofNullable(orderRes.getOrderExt()).orElseGet(OrderExt::new);
                    orderExt.setCancelReason(reason);
                    orderExt.setCloseReason(reason);
                    return orderExt;
                })
                .orElse(null);
        batchUpdateOrderState(Collections.singletonList(orderNo), orderRes.getOrderState(), OrderEnum.State.CLOSE, updateOrderExt);
        if (orderRes.getOrderState() == OrderEnum.State.CHANNEL_WAIT_PAY) {
            SellAfterRefundReq sellAfterRefundReq = new SellAfterRefundReq();
            sellAfterRefundReq.setOrderNo(orderRes.getOrderNo());
            sellAfterRefundReq.setRefundAmount(Money.ZERO);
            // FIXME
//            sellAfterRefundReq.setSellAfterOrderNo(orderNo);
            MemberRefundRes memberRefundRes = balancePayApi.sellAfterRefund(sellAfterRefundReq);
            if (StrUtil.isNotBlank(memberRefundRes.getRefundWarnMsg())) {
                ThrowsException.exception(OrderErrorCode.REFUND_FAIL, memberRefundRes.getRefundWarnMsg());
            }
        }
        if (Objects.isNull(SecurityUtils.getAccountId())) {
            localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(orderRes), orderRes.getOrderState(), OrderEnum.State.CLOSE, AccountEnum.Identity.PLATFORM.getCode(), AccountEnum.Identity.PLATFORM);
        } else {
            localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(orderRes), orderRes.getOrderState(), OrderEnum.State.CLOSE, SecurityUtils.getAccountId(), SecurityUtils.getIdentity());
        }
        // 取消订单不触结算: 理由同 memberCancelOrder, 容器自发货节点才建
    }

    /**
     * 会员删除订单
     *
     * <p>仅已完成(SUCCESS)的订单允许删除; 其余状态一律拒绝, 待支付应先走取消。
     * 删除只置 show_del_flag=NO 隐藏会员端展示, 不动订单状态与数据;
     * 订单不存在与不属于当前会员返回同一错误, 避免暴露他人订单</p>
     *
     * @param orderNo 交易单号
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void memberDeleteOrder(String orderNo) {
        Long memberId = SecurityUtils.getAccountId();
        OrderQuery query = new OrderQuery();
        query.setOrderNo(orderNo);
        query.setMemberId(memberId);
        OrderDTO order = orderRepository.order(query);
        ThrowsException.isTrue(order == null, OrderErrorCode.NOT_EXISTS);
        ThrowsException.isTrue(OrderEnum.State.SUCCESS != order.getOrderState(), OrderErrorCode.MEMBER_DELETE_STATE_ERROR);
        int rows = orderRepository.memberDeleteOrder(orderNo, memberId, OrderEnum.State.SUCCESS);
        ThrowsException.isTrue(rows == 0, OrderErrorCode.MEMBER_DELETE_STATE_ERROR);
    }

    /**
     * 触发订单状态同步
     *
     * 
     *
     * @param orderNoList    交易单ID列表, 可为 null
     * @param skuOrderNoList SKU订单ID列表, 可为 null
     * @return 状态变更结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public TripOrderChangeRes tripOrderChange(List<String> orderNoList, List<String> skuOrderNoList) {
        TripOrderChangeRes tripOrderChangeRes = new TripOrderChangeRes();
        if (CollUtil.isEmpty(orderNoList)) {
            return tripOrderChangeRes;
        }
        for (String orderNo : orderNoList) {
            OrderQuery query = new OrderQuery();
            query.setOrderNo(orderNo);
            OrderDTO order = orderRepository.order(query);
            if (order == null) {
                continue;
            }
            // 列表查替代 checkOrderState 的 MIN 聚合: 主单目标态 = min(全部 SKU 行状态)
            SkuOrderQuery skuQuery = new SkuOrderQuery();
            skuQuery.setOrderNo(orderNo);
            OrderEnum.State target = orderRepository.skuOrderList(skuQuery).getRecords().stream()
                    .map(SkuOrderDTO::getOrderState)
                    .filter(Objects::nonNull)
                    .min(Comparator.comparing(OrderEnum.State::getCode))
                    .orElse(order.getOrderState());
            if (target == order.getOrderState()) {
                continue;
            }
            // 修改交易单状态: sourceState 作 CAS 条件, 并发下只有一个请求生效
            int effectRow = orderRepository.batchUpdateOrderState(
                    List.of(orderNo), order.getOrderState(), target, null);
            if (effectRow <= 0) {
                continue;
            }
            tripOrderChangeRes.getOrderStateChange()
                    .add(new TripOrderChangeRes.Item(order.getId(), order.getOrderState(), target));
            // 订单状态业务事件 订阅方自行决定是否通知开发者
            localMessageApi.publishOrderState(order.getOrderType(), order.getChannelId(),
                    order.getOutOrderNo(), order.getOrderState(), target);
        }
        return tripOrderChangeRes;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean thirdPartyCloseOrder(String orderNo) {
        OrderQuery query = new OrderQuery();
        query.setOrderNo(orderNo);
        OrderDTO order = orderRepository.order(query);
        if (order == null) {
            log.warn(StrUtil.format("三方关闭订单不存在，orderNo：{}", orderNo));
            return false;
        }
        OrderEnum.State currentState = order.getOrderState();
        if (currentState == OrderEnum.State.CLOSE) {
            return true;
        }
        if (currentState == null || !OrderStateMachine.canTransit(currentState, OrderEnum.State.CLOSE)) {
            log.warn(StrUtil.format("三方关闭订单状态不允许，orderNo：{}，state：{}", orderNo, currentState));
            return false;
        }
        SkuOrderQuery skuQuery = new SkuOrderQuery();
        skuQuery.setOrderNo(orderNo);
        List<SkuOrderDTO> skuOrders = orderRepository.skuOrderList(skuQuery).getRecords();
        if (CollUtil.isEmpty(skuOrders)) {
            log.warn(StrUtil.format("三方关闭订单无SKU，orderNo：{}", orderNo));
            return false;
        }
        if (skuOrders.stream().anyMatch(sku -> sku.getOrderState() == OrderEnum.State.SUCCESS)) {
            log.warn(StrUtil.format("三方关闭订单存在已完成SKU，orderNo：{}", orderNo));
            return false;
        }
        Map<OrderEnum.State, List<SkuOrderDTO>> closableSkus = skuOrders.stream()
                .filter(sku -> sku.getOrderState() != null
                        && sku.getOrderState() != OrderEnum.State.CLOSE
                        && sku.getOrderState() != OrderEnum.State.SUCCESS)
                .collect(Collectors.groupingBy(SkuOrderDTO::getOrderState, LinkedHashMap::new, Collectors.toList()));
        closableSkus.forEach((sourceState, skus) -> {
            List<String> skuOrderNos = skus.stream().map(SkuOrderDTO::getSkuOrderNo).toList();
            int rows = orderRepository.batchUpdateSkuOrderState(skuOrderNos, sourceState, OrderEnum.State.CLOSE,
                    new SkuOrderCommand());
            if (rows != skuOrderNos.size()) {
                ThrowsException.platformMsg(BaseErrorCode.EXECUTE,
                        "三方关闭SKU状态更新失败，orderNo：" + orderNo);
            }
        });
        OrderExt orderExt = Optional.ofNullable(order.getOrderExt()).orElseGet(OrderExt::new);
        orderExt.setCancelReason("会订货回调关闭");
        orderExt.setCloseReason("会订货回调关闭");
        int rows = orderRepository.batchUpdateOrderState(List.of(orderNo), currentState, OrderEnum.State.CLOSE,
                orderExt);
        if (rows <= 0) {
            ThrowsException.platformMsg(BaseErrorCode.EXECUTE, "三方关闭订单状态更新失败，orderNo：" + orderNo);
            return false;
        }
        closableSkus.forEach((sourceState, skus) -> skus.forEach(sku -> localMessageApi.publishSkuOrderState(
                sku.getSkuOrderNo(), orderNo, order.getOutOrderNo(), order.getChannelId(), sku.getSupplierId(),
                order.getOrderType(), sourceState, OrderEnum.State.CLOSE)));
        localMessageApi.publishOrderState(order.getOrderType(), order.getChannelId(), order.getOutOrderNo(),
                currentState, OrderEnum.State.CLOSE);
        OrderVO orderVO = TransferUtils.transfer(order, OrderVO.class);
        localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(orderVO), currentState,
                OrderEnum.State.CLOSE, AccountEnum.Identity.PLATFORM.getCode(), AccountEnum.Identity.PLATFORM);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void orderRefundUpdateState(String orderNo, List<RefundItemVO> refundItems) {
        // 本售后单各 SKU 退款数量 (同 SKU 多张部分售后可并行, 计数只按本单移位)
        Map<String, Integer> refundCountMap = refundCountBySkuOrder(refundItems);
        if (refundCountMap.isEmpty()) {
            return;
        }
        // 1. 列表查: 主单 + 该单全部 SKU 行(主单 min 收敛需全部行, 与旧 GROUP BY order_no 同语义)
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOrderNo(orderNo);
        OrderDTO order = orderRepository.order(orderQuery);
        if (order == null) {
            return;
        }
        SkuOrderQuery skuQuery = new SkuOrderQuery();
        skuQuery.setOrderNo(orderNo);
        List<SkuOrderDTO> allSkus = orderRepository.skuOrderList(skuQuery).getRecords();
        Map<String, SkuOrderDTO> beforeMap = allSkus.stream()
                .collect(Collectors.toMap(SkuOrderDTO::getSkuOrderNo, Function.identity(), (a, b) -> a));

        // 2. SKU 退款态: 按本单数量移位 refunding→refunded, 全退行置 CLOSE(部分退保持原态); 0 行 = 超退被拦截
        Set<String> closedSkuNos = new HashSet<>();
        for (Map.Entry<String, Integer> entry : refundCountMap.entrySet()) {
            int effectRow = orderRepository.skuOrderEditForRefundPass(entry.getKey(), entry.getValue());
            if (effectRow <= 0) {
                log.error(StrUtil.format("售后通过 SKU 计数移位未命中(疑似超退), orderNo={}, skuOrderNo={}, count={}",
                        orderNo, entry.getKey(), entry.getValue()));
                continue;
            }
            SkuOrderDTO before = beforeMap.get(entry.getKey());
            if (before != null && isFullyRefunded(before, entry.getValue())) {
                closedSkuNos.add(entry.getKey());
            }
        }

        // 3. 逐行投 SKU 状态变更(仅状态真变的行; before 取自步骤 1 的改前快照)
        for (String skuOrderNo : closedSkuNos) {
            SkuOrderDTO before = beforeMap.get(skuOrderNo);
            if (before.getOrderState() == null || before.getOrderState() == OrderEnum.State.CLOSE) {
                continue;
            }
            localMessageApi.publishSkuOrderState(skuOrderNo, orderNo, order.getOutOrderNo(),
                    order.getChannelId(), before.getSupplierId(), order.getOrderType(),
                    before.getOrderState(), OrderEnum.State.CLOSE);
        }

        // 4. 主单收敛: min(全部 SKU 行的 after 状态)
        OrderEnum.State target = allSkus.stream()
                .map(sku -> closedSkuNos.contains(sku.getSkuOrderNo()) ? OrderEnum.State.CLOSE : sku.getOrderState())
                .filter(Objects::nonNull)
                .min(Comparator.comparing(OrderEnum.State::getCode))
                .orElse(order.getOrderState());

        // 5. CAS 改主单 + 投 order:state
        if (target != order.getOrderState()) {
            int effectRow = orderRepository.batchUpdateOrderState(
                    List.of(orderNo), order.getOrderState(), target, null);
            if (effectRow > 0) {
                localMessageApi.publishOrderState(order.getOrderType(), order.getChannelId(),
                        order.getOutOrderNo(), order.getOrderState(), target);
            }
        }
    }

    /**
     * 售后明细按 SKU 订单号汇总退款数量
     *
     * @param refundItems 售后明细
     * @return SKU 订单号 → 本单退款数量, 保持明细顺序
     */
    static Map<String, Integer> refundCountBySkuOrder(List<RefundItemVO> refundItems) {
        Map<String, Integer> refundCountMap = new LinkedHashMap<>();
        if (CollUtil.isEmpty(refundItems)) {
            return refundCountMap;
        }
        for (RefundItemVO item : refundItems) {
            if (item != null && StrUtil.isNotBlank(item.getSkuOrderNo()) && item.getCount() != null && item.getCount() > 0) {
                refundCountMap.merge(item.getSkuOrderNo(), item.getCount(), Integer::sum);
            }
        }
        return refundCountMap;
    }

    /**
     * 改前计数判本单退款后是否整行全退
     *
     * <p>与 {@code skuOrderEditForRefundPass} 的 SQL 判定同口径: 改前已售后 + 本单数量达到购买数量</p>
     *
     * @param sku         SKU 行(须为退款改动前的快照)
     * @param refundCount 本售后单退款数量
     * @return true=本次退款后整行全退, 状态将被置为 CLOSE
     */
    static boolean isFullyRefunded(SkuOrderDTO sku, int refundCount) {
        Integer count = sku.getCount();
        if (count == null || count <= 0) {
            return false;
        }
        int refunded = sku.getRefundedCount() == null ? 0 : sku.getRefundedCount();
        return refunded + refundCount >= count;
    }

    @Override
    public OrderCreateRes getPrePayOrder(MemberOrderCreateCommand memberOrderCreateCommand) {
        OrderCreateRes prePayOrder = orderRepository.getPrePayOrder(memberOrderCreateCommand);
        if (Objects.nonNull(prePayOrder)) {
            long remainingTime = orderRepository.getPrePayOrderExpire(memberOrderCreateCommand);
            prePayOrder.setRemainTime(remainingTime);
        }
        return prePayOrder;
    }

    @Override
    public void deliverEdit(DeliverCodeCommand deliverCommand) {
        Long id = deliverCommand.getId();
        if (id == null) {
            ThrowsException.exception(BaseErrorCode.PARAM, "ID不能为空！");
        }
        long deliverId = Math.abs(id);
        DeliverVO deliverVO = orderRepository.deliver(deliverId);
        ThrowsException.isTrue(deliverVO == null, BaseErrorCode.NODATA, "发货单");
        OrderQuery query = new OrderQuery();
        query.setOrderNo(deliverVO.getOrderNo());
        OrderDTO order = orderRepository.order(query);
        ThrowsException.isTrue(order == null, OrderErrorCode.NOT_EXISTS);
        // 收货后不可再改物流: 已收货/已完成/已关闭拦截; 拆单未发完时主单仍为待发货, 放行
        OrderEnum.State state = order.getOrderState();
        ThrowsException.isFalse(OrderEnum.State.getAllowEditDeliverStates().contains(state),
                DeliverErrorCode.DELIVER_EDIT_STATE_CANNOT, state == null ? "未知" : state.getValue());
        if (id > 0) {
            Deliver deliver = new Deliver();
            deliver.setId(deliverId);
            deliver.setExpressNo(deliverCommand.getExpressNo());
            deliver.setExpressCompanyName(LogisticsMethod.normalizeCompanyName(deliverCommand.getExpressCompanyName()));
            deliver.setExpressMobile(deliverCommand.getExpressMobile());
            orderRepository.deliverSave(deliver);
        } else {
            orderRepository.deliverDelete(deliverId);
        }
    }

    @Override
    public Map<Long, Money> validateOrderShipChange(OrderRes orderRes, ShipVO shipVO) {
        // 1. 基础校验：订单聚合对象非空
        ThrowsException.isTrue(Objects.isNull(orderRes), OrderErrorCode.NOT_EXISTS);

        List<SkuOrderVO> skuOrderList = orderRes.getSkuOrderList();

        // 2. 校验订单状态是否允许修改收货地址
        OrderEnum.State currentState = orderRes.getOrderState();
        Set<OrderEnum.State> allowModifyStates = OrderEnum.State.getAllowModifyShipStates();
        if (!allowModifyStates.contains(currentState)) {
            String stateInfo = currentState != null ? currentState.getValue() : "未知状态";
            ThrowsException.exception(OrderErrorCode.SHIP_CHANGE_STATE_ERROR, stateInfo);
        }

        // 3. 构建商品校验列表并调用接口做基础校验
        List<GoodsVO> goodsList = skuOrderList.stream()
                .map(item -> {
                    GoodsVO goodsVO = new GoodsVO();
                    goodsVO.setStoreGoodsId(item.getStoreSkuId());
                    goodsVO.setSkuId(item.getSkuId());
                    goodsVO.setNum(item.getCount());
                    return goodsVO;
                }).collect(Collectors.toList());

        OrderGoodsCheckReq checkReq = new OrderGoodsCheckReq();
        checkReq.setChannelId(orderRes.getChannelId())
                .setStoreId(orderRes.getStoreId())
                .setShipAreaCode(shipVO.getShipAreaCode())
                .setShipProvinceCode(shipVO.getShipProvinceCode())
                .setShipCityCode(shipVO.getShipCityCode());
        PlatformResult<OrderGoodsCheckV2Res> checkResult = goodsApi.orderCheck(checkReq, goodsList);
        ThrowsException.isFalse(checkResult.isSuccess(), BaseErrorCode.PARAM, checkResult.getMessage());
        OrderGoodsCheckV2Res checkResData = checkResult.getData();

        // 4. 校验商品信息（SPU存在性 + 外部商品限制）
        List<Long> spuIdList = skuOrderList.stream().map(SkuOrderVO::getSpuId).distinct().collect(Collectors.toList());
        ThrowsException.isTrue(CollUtil.isEmpty(spuIdList), OrderErrorCode.SHIP_CHANGE_GOODS_EMPTY);

        List<ApiSpuVO> apiSpuVOS = goodsApi.apiSpuVOList(spuIdList);
        ThrowsException.isTrue(CollUtil.isEmpty(apiSpuVOS), OrderErrorCode.SHIP_CHANGE_GOODS_NOT_FOUND);

        // 外部商品（channelType=2）不允许修改地址
        apiSpuVOS.forEach(apiSpuVO -> {
            ThrowsException.isTrue(apiSpuVO.getChannelType() == SpuEnum.ChannelType.OUT, OrderErrorCode.SHIP_CHANGE_EXTERNAL_GOODS);
        });

        // 5. 返回最新运费（用于后续对比是否变动）
        return checkResData.getGoodsFreight();
    }

    /**
     * 校验运费是否变动（独立封装，便于两处复用）
     *
     * 
     */
    @Override
    public void validateFreightUnchanged(OrderRes orderRes, Map<Long, Money> goodsFreight) {
        Map<Long, List<SkuOrderVO>> skuGroupBySpu = orderRes.getSkuOrderList().stream()
                .collect(Collectors.groupingBy(SkuOrderVO::getSpuId));
        skuGroupBySpu.forEach((spuId, skuList) -> {
            Money oldFreight = Money.sumBy(skuList, it -> it.getAmount() == null ? null : it.getAmount().getFreightAmount());
            Money newFreight = Optional.ofNullable(goodsFreight.get(spuId)).orElse(Money.ZERO);
            ThrowsException.isFalse(Objects.equals(oldFreight, newFreight), OrderErrorCode.FREIGHT_CHANGED);
        });
    }

    /**
     * 数据库层更新收货地址（封装，便于复用）
     */
    @Override
    public void updateOrderShipDb(String orderNo, ShipVO shipVOJson) {
        orderRepository.updateOrderShip(orderNo, shipVOJson);
    }

    // ------------------------------ 简化后的changeOrderShip方法 ------------------------------
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean changeOrderShip(OrderShipCommand command) {
        // 1. 查询订单聚合对象
        OrderRes orderRes = orderAggVO(command.getOrderNo());

        // 2. 调用核心校验逻辑（复用所有前置校验）
        Map<Long, Money> goodsFreight = validateOrderShipChange(orderRes, command.getShipVO());

        // 3. 校验运费是否变动
        validateFreightUnchanged(orderRes, goodsFreight);

        // 4. 执行数据库更新
        updateOrderShipDb(command.getOrderNo(), command.getShipVO());

        return Boolean.TRUE;
    }

    @Override
    public OrderRes orderAggVO(String orderNo) {
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOrderNo(orderNo);
        OrderDTO orderDTO = orderRepository.order(orderQuery);
        OrderRes orderRes = TransferUtils.transfer(orderDTO, OrderRes.class);
        SkuOrderQuery skuOrderQuery = new SkuOrderQuery();
        skuOrderQuery.setOrderNo(orderDTO.getOrderNo());
        skuOrderQuery.resetQueryList();
        orderRes.setSkuOrderList(TransferUtils.transfers(
                orderRepository.skuOrderList(skuOrderQuery).getRecords(), SkuOrderVO.class));
        return orderRes;
    }

    @Override
    public OrderRes orderAggVO(OrderQuery query) {
        OrderDTO orderDTO = orderRepository.order(query);
        ThrowsException.isNull(orderDTO, BaseErrorCode.PARAM, "订单不存在");
        OrderRes orderRes = TransferUtils.transfer(orderDTO, OrderRes.class);
        SkuOrderQuery skuOrderQuery = new SkuOrderQuery();
        skuOrderQuery.setOrderNo(orderDTO.getOrderNo());
        skuOrderQuery.resetQueryList();
        orderRes.setSkuOrderList(TransferUtils.transfers(
                orderRepository.skuOrderList(skuOrderQuery).getRecords(), SkuOrderVO.class));
        return orderRes;
    }

    @Override
    public Page<OrderRes> orderAggVOList(OrderQuery query) {
        Page<OrderDTO> orderPage = orderRepository.orderList(query);
        List<String> orderNoList = orderPage.getRecords().stream().map(OrderDTO::getOrderNo).collect(Collectors.toList());
        Page<OrderRes> resultPage = new Page<>(orderPage.getCurrent(), orderPage.getSize(), orderPage.getTotal());
        if (CollUtil.isEmpty(orderNoList)) {
            return resultPage;
        }

        Map<String, List<SkuOrderDTO>> skuOrderMap = orderRepository.skuOrderListByOrderNos(orderNoList).stream()
                .collect(Collectors.groupingBy(SkuOrderDTO::getOrderNo));
        List<OrderRes> records = TransferUtils.transfers(orderPage.getRecords(), orderDTO -> {
            OrderRes orderRes = TransferUtils.transfer(orderDTO, OrderRes.class);
            orderRes.setSkuOrderList(TransferUtils.transfers(
                    skuOrderMap.getOrDefault(orderDTO.getOrderNo(), Collections.emptyList()), SkuOrderVO.class));
            return orderRes;
        });
        resultPage.setRecords(records);
        return resultPage;
    }

    @Override
    public Page<OrderVO> orderPage(OrderQuery orderQuery) {
        Page<OrderDTO> dtoPage = orderRepository.orderList(orderQuery);
        return TransferUtils.transferPage(dtoPage, OrderVO.class);
    }

    @Override
    public int batchUpdateOrderState(List<String> orderNoList, OrderEnum.State sourceState, OrderEnum.State toState, OrderExt orderExt) {
        int rows = orderRepository.batchUpdateOrderState(orderNoList, sourceState, toState, orderExt);
        orderRepository.batchUpdateSkuOrderState(orderNoList, sourceState, toState);
        return rows;
    }

    @Override
    public List<OrderDTO> listDOByOrderStateAndUpdateTimeLessThan(OrderEnum.State orderState, LocalDateTime updateTime) {
        return orderRepository.listDOByOrderStateAndUpdateTimeLessThan(orderState, updateTime);
    }

    @Override
    public void orderEdit(OrderDTO orderEdit) {
        orderRepository.orderSave(orderEdit);
    }

    @Override
    public void orderCommissionRecord(String orderNo, Money balanceTotal, Money cciTotal) {
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOrderNo(orderNo);
        OrderDTO order = orderRepository.order(orderQuery);
        if (order == null) {
            log.warn(StrUtil.format("分佣总额回填未命中订单, 需人工核查: orderNo={}", orderNo));
            return;
        }
        OrderDTO orderEdit = new OrderDTO();
        orderEdit.setId(order.getId());
        orderEdit.setCommissionBalanceTotal(balanceTotal);
        orderEdit.setCommissionCciTotal(cciTotal);
        orderRepository.orderSave(orderEdit);
    }

    @Override
    public Map<Long, List<DeliverVO>> orderDeliverInfo(String orderNo) {
        List<DeliverVO> deliverVOS = orderRepository.deliverListByOrderNo(orderNo);
        //组装数据
        Map<Long, List<DeliverVO>> deliverVOList = new HashMap<>();
        for (DeliverVO deliverVO : deliverVOS) {
            for (DeliverItemVO deliverItemVO : deliverVO.getItem()) {
                if (!deliverVOList.containsKey(deliverItemVO.getSkuId())) {
                    deliverVOList.put(deliverItemVO.getSkuId(), new ArrayList<>());
                    deliverVOList.get(deliverItemVO.getSkuId()).add(deliverVO);
                } else {
                    deliverVOList.get(deliverItemVO.getSkuId()).add(deliverVO);
                }
            }
        }
        return deliverVOList;
    }

    @Override
    public List<LogisticsTrack> orderTrack(String orderNo) {
        List<DeliverVO> deliverVOS = orderRepository.deliverListByOrderNo(orderNo);
        if (CollUtil.isEmpty(deliverVOS)) {
            return Collections.emptyList();
        }
        List<LogisticsTrack> tracks = new ArrayList<>(deliverVOS.size());
        for (DeliverVO deliverVO : deliverVOS) {
            if (StrUtil.isBlank(deliverVO.getExpressNo())) {
                continue;
            }
            try {
                tracks.add(LogisticsMethod.queryTrack(deliverVO.getExpressCompanyName(), deliverVO.getExpressNo()));
            } catch (Exception e) {
                // 单包裹查不到不阻断整单展示: 降级为无节点轨迹, 前端仍能看到公司与单号
                log.warn(StrUtil.format("查询快递轨迹失败 orderNo={} expressNo={} msg={}",
                        orderNo, deliverVO.getExpressNo(), e.getMessage()));
                tracks.add(degradeTrack(deliverVO));
            }
        }
        return tracks;
    }

    @Override
    public int scanLogisticsSigned() {
        // 扫描窗口 = 待收货交易单的发货单 (自动/人工收货后离开窗口); 签收防重由上链记录表 (biz_type, biz_no) 幂等兜底
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOrderStateList(List.of(OrderEnum.State.WAIT_RECEIVE));
        List<String> orderNos = orderRepository.orderNoList(orderQuery);
        if (CollUtil.isEmpty(orderNos)) {
            return 0;
        }
        DeliverQuery query = new DeliverQuery();
        query.setOrderNoList(orderNos);
        // 运单号空白的发货单查不到轨迹, 内存过滤留待补录运单号后的下一轮
        List<DeliverVO> deliverList = orderRepository.deliverListByQuery(query).stream()
                .filter(deliver -> StrUtil.isNotBlank(deliver.getExpressNo()))
                .toList();
        if (CollUtil.isEmpty(deliverList)) {
            return 0;
        }
        int signedCount = 0;
        for (DeliverVO deliver : deliverList) {
            // 单条失败只记日志, 不中断整批(避免脏数据卡死其余包裹签收)
            try {
                if (scanOneSigned(deliver)) {
                    signedCount++;
                }
            } catch (Exception e) {
                log.error(StrUtil.format("物流签收扫描单条处理失败, orderNo={}, expressNo={}",
                        deliver.getOrderNo(), deliver.getExpressNo()), e);
            }
        }
        log.debug(StrUtil.format("物流签收扫描完成, 扫描包裹 {} 条, 投递签收事件 {} 条", deliverList.size(), signedCount));
        return signedCount;
    }

    /**
     * 扫描单个发货单: 查轨迹, 已签收则投递签收事件
     *
     * <p>已投递的重复事件经上链记录表 (biz_type, biz_no=运单号) 幂等兜底, 不产生第二条存证</p>
     *
     * @param deliver 发货单
     * @return true = 本次已投递签收事件
     */
    private boolean scanOneSigned(DeliverVO deliver) {
        LogisticsTrack track = LogisticsMethod.queryTrack(deliver.getExpressCompanyName(), deliver.getExpressNo());
        if (!Boolean.TRUE.equals(track.getSigned())) {
            return false;
        }
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOrderNo(deliver.getOrderNo());
        OrderDTO order = orderRepository.order(orderQuery);
        if (order == null) {
            // 交易单缺失无法组事件 (脏数据人工介入), 每轮 warn 提示
            log.warn(StrUtil.format("物流签收扫描未找到交易单, 跳过, orderNo={}, expressNo={}",
                    deliver.getOrderNo(), deliver.getExpressNo()));
            return false;
        }
        LogisticsSignedEvent event = new LogisticsSignedEvent();
        event.setOrderId(order.getId());
        event.setOrderNo(order.getOrderNo());
        event.setOutOrderNo(order.getOutOrderNo());
        event.setExpressCompanyName(deliver.getExpressCompanyName());
        event.setExpressCompanyCode(track.getExpressCompanyCode());
        event.setExpressNo(deliver.getExpressNo());
        event.setSupplierId(order.getSupplierId());
        event.setChannelId(order.getChannelId());
        event.setOrderType(order.getOrderType());
        event.setSignedAt(signedAtOf(track));
        localMessageApi.publishOrderSigned(event);
        return true;
    }

    /**
     * 取物流签收时间: 轨迹节点时间倒序, 取首节点时间解析, 解析失败取当前时刻
     *
     * @param track 快递轨迹
     * @return 签收时间
     */
    private LocalDateTime signedAtOf(LogisticsTrack track) {
        if (CollUtil.isEmpty(track.getNodes()) || StrUtil.isBlank(track.getNodes().get(0).getTime())) {
            return LocalDateTime.now();
        }
        try {
            return LocalDateTimeUtil.parse(track.getNodes().get(0).getTime());
        } catch (Exception e) {
            log.warn(StrUtil.format("物流签收时间解析失败, 取扫描时刻, expressNo={}", track.getExpressNo()));
            return LocalDateTime.now();
        }
    }

    /**
     * 轨迹查询失败降级
     *
     * @param deliverVO 发货单
     * @return 仅含公司与单号的空轨迹
     */
    private LogisticsTrack degradeTrack(DeliverVO deliverVO) {
        LogisticsTrack track = new LogisticsTrack();
        track.setExpressCompanyName(deliverVO.getExpressCompanyName());
        track.setExpressNo(deliverVO.getExpressNo());
        track.setSigned(false);
        track.setNodes(Collections.emptyList());
        return track;
    }

    /**
     * 填充物流信息
     */
    private void buildDeliver(Map<Long, List<DeliverVO>> map, OrderRes spuOrderRes) {
        if (map != null) {
            for (SkuOrderVO skuOrderVO : spuOrderRes.getSkuOrderList()) {
                List<DeliverVO> deliverList = map.get(skuOrderVO.getSkuId());
                if (deliverList != null) {
                    skuOrderVO.setDeliverVOList(deliverList);
                }
            }
        }
    }

    @Override
    public OrderStateRecordEntity createStateRecord(OrderStateRecordEntity entity) {
        // 领域规则校验 - 新增必备字段非空校验
        Assert.notNull(entity, "订单状态记录不能为空");
        Assert.hasText(entity.getOrderNo(), "交易单号不能为空");
        Assert.notNull(entity.getBeforeOrderState(), "变更前订单状态不能为空");
        Assert.notNull(entity.getAfterOrderState(), "变更后订单状态不能为空");
        Assert.notNull(entity.getOperateTime(), "操作时间不能为空");
        Assert.isNull(entity.getId(), "新增时ID必须为空");

        // 兼容 BaseDO 的 creatorId/createTime: 状态记录的操作人/操作时间直接复用
        // creatorId/createTime, 不再新增 operator_id/operate_time 列
        if (entity.getCreatorId() == null && entity.getOperatorId() != null) {
            entity.setCreatorId(entity.getOperatorId());
        }
        LocalDateTime now = LocalDateTime.now();
        if (entity.getCreateTime() == null) {
            entity.setCreateTime(entity.getOperateTime() != null ? entity.getOperateTime() : now);
        }
        if (entity.getUpdateTime() == null) {
            entity.setUpdateTime(now);
        }

        // 调用仓储层保存
        return orderRepository.createStateRecord(entity);
    }

    @Override
    public Page<OrderStateRecordVO> recordPage(OrderStateRecordQuery query) {
        Page<OrderStateRecordEntity> dtoPage = orderRepository.recordPage(query);
        return TransferUtils.transferPage(dtoPage, OrderStateRecordVO.class);
    }

    @Override
    public List<OrderStateRecordVO> recordListByOrderNo(String orderNo) {
        List<OrderStateRecordEntity> list = orderRepository.recordListByOrderNo(orderNo);
        return TransferUtils.transfers(list, OrderStateRecordVO.class);
    }

    @Override
    public OrderCreateRes createOrder(OrderGoodsCheckV2Res data, OrderCreateCommand orderCreateCommand) {
        List<StoreGoodsDetailRpcVO> goodsInfo = data.getGoodsInfo();
        List<FreightCalcCommand> freightCommands = data.getFreightCommands();

        // 起购数量校验(按 SKU 汇总下单数量)
        validateBuyStartQty(goodsInfo);

        // 1. 计算运费（通过 FreightDomain）
        Map<Long, Money> goodsFreight = calculateFreight(freightCommands);

        // 获取渠道商当前服务费比例
        ChannelNowServiceFeeRes channelNowServiceFee = channelApi.queryNowServiceFee(goodsInfo.get(0).getChannelId());
        Long orderId = SnowflakeGenerator.getSnowflakeId();
        String orderNo = BusinessCodeUtil.generate(BusinessType.ORDER);
        List<SkuOrderVO> skuOrderList = new ArrayList<>();
        Set<Long> freightFilledSpuId = new HashSet<>();
        LocalDateTime now = LocalDateTime.now();
        // 构建订单数据
        if (StrUtil.isEmpty(orderCreateCommand.getOutOrderNo())) {
            orderCreateCommand.setOutOrderNo(orderId.toString());
        }
        for (StoreGoodsDetailRpcVO orderGoodsInfoVO : goodsInfo) {
            Long spuId = resolveSpuId(orderGoodsInfoVO);
            SettleEnum.Type settleOrderType = supplierApi.settleOrderType(orderGoodsInfoVO.getSupplierId());
            SkuOrderVO skuOrder = buildSkuOrder(orderGoodsInfoVO, orderNo, channelNowServiceFee, settleOrderType, now);
            if (freightFilledSpuId.add(spuId)) {
                skuOrder.getAmount().setFreightAmount(Optional.ofNullable(goodsFreight.get(spuId)).orElse(Money.ZERO));
            }
            // sku 根字段来源平台: null=内部单, 三方单(如乐态 openapi)必有值
            skuOrder.setPlatformType(orderCreateCommand.getPlatformType());
            skuOrderList.add(skuOrder);
        }
        //生成交易单
        OrderDTO order = new OrderDTO();
        order.init(orderCreateCommand, orderId, skuOrderList);
        order.setOrderNo(orderNo);
        // 活动标记落泛化扩展列: ext_column2 存活动ID (订单表活动标记唯一真源), 类型 ext_column1 落库前按其推导;
        // 活动数据本体 (编号/快照/实扣) 归活动订单关联表
        order.setExtColumn2(orderCreateCommand.getActivityId());
        fillOrderContext(order, data);
        order.setCreateTime(now);
        //组装交易单聚合
        OrderRes orderRes = TransferUtils.transfer(order, OrderRes.class);
        orderRes.setSkuOrderList(skuOrderList);
        OrderCreateRes orderCreateRes = new OrderCreateRes(orderId, order.getOrderNo(), order.getOrderState(), orderRes);
        //前端使用的支付倒计时
        orderCreateRes.setRemainTime(LocalDateTime.now().plusMinutes(30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
        // 下单即发布: 订单状态 NEW(非已支付), 携带交易额
        localMessageApi.publishOrderCreated(orderId, order.getAmount().getTotalAmount(), now);
        return orderCreateRes;
    }

    /**
     * 校验 SKU 起购数量
     *
     * <p>按 skuId 汇总下单数量(同 SKU 多行合并), 低于 {@code sku.buy_start_qty} 拦截下单;
     * 未配置起购数量(null 或小于 1)视为不限</p>
     *
     * @param goodsInfo 下单商品明细
     */
    private void validateBuyStartQty(List<StoreGoodsDetailRpcVO> goodsInfo) {
        if (CollUtil.isEmpty(goodsInfo)) {
            return;
        }
        Map<Long, Integer> skuNumMap = goodsInfo.stream()
                .filter(it -> it.getSkuId() != null && it.getBugNum() != null)
                .collect(Collectors.toMap(StoreGoodsDetailRpcVO::getSkuId, StoreGoodsDetailRpcVO::getBugNum,
                        Integer::sum));
        for (StoreGoodsDetailRpcVO goods : goodsInfo) {
            Integer buyStartQty = goods.getBuyStartQty();
            if (buyStartQty == null || buyStartQty < 1) {
                continue;
            }
            Integer num = skuNumMap.getOrDefault(goods.getSkuId(), 0);
            if (num < buyStartQty) {
                ThrowsException.exceptionMsg(SpuErrorCode.BUY_START_QTY, StrUtil.format("{}起购数量为{}件, 当前购买{}件",
                        StrUtil.blankToDefault(goods.getSkuName(), "商品"), buyStartQty, num));
            }
        }
    }

    /**
     * 计算运费
     */
    private Map<Long, Money> calculateFreight(List<FreightCalcCommand> commands) {
        Map<Long, Money> freightMap = new HashMap<>();

        if (commands == null || commands.isEmpty()) {
            return freightMap;
        }

        for (FreightCalcCommand command : commands) {
            try {
                // 调用 FreightDomain 计算运费
                Money freight = freightDomain.calculateFreight(command);
                freightMap.put(command.getSpuId(), freight);
            } catch (Exception e) {
                log.error(StrUtil.format("计算运费失败，spuId={}", command.getSpuId()), e);
                freightMap.put(command.getSpuId(), Money.ZERO);
            }
        }

        return freightMap;
    }

    @Override
    public void savePrePayOrder(OrderCreateRes order, MemberOrderCreateCommand memberOrderCreateCommand) {
        orderRepository.savePrePayOrder(order, memberOrderCreateCommand);
    }

    /**
     * 解析供应商结算用的供货单价
     *
     * <p>取值口径(96-R3): ① {@code sku.supply_price}(SKU 供货价, 最精确);
     * ② 兜底 {@code spuSupplyPrice}(SPU 审核通过时按 SKU 供货价聚合的最低价, 由铺货侧装配);
     * ③ 两者皆空则显式抛错拦截下单。禁止静默回退建议零售价({@code spu.unit_price})或按 0 元继续,
     * 否则供应商结算金额虚高/白送, 资金口径不可追溯。</p>
     *
     * @param orderGoodsInfoVO 铺货商品明细
     * @return 供货单价, 恒非 null
     */
    /**
     * 取铺货行关联的平台商品ID
     *
     * <p>规格行 {@code goodsId} 指向商品级铺货行主键, 平台商品ID 必须取 {@code spuId};
     * 存量行 spuId 缺失时回落 goodsId。</p>
     *
     * @param orderGoodsInfoVO 铺货商品明细
     * @return 平台商品ID
     */
    private static Long resolveSpuId(StoreGoodsDetailRpcVO orderGoodsInfoVO) {
        return orderGoodsInfoVO.getSpuId() != null ? orderGoodsInfoVO.getSpuId() : orderGoodsInfoVO.getGoodsId();
    }

    private Money resolveSupplierUnitPrice(StoreGoodsDetailRpcVO orderGoodsInfoVO) {
        if (orderGoodsInfoVO.getSkuSupplyPrice() != null) {
            return orderGoodsInfoVO.getSkuSupplyPrice();
        }
        if (orderGoodsInfoVO.getSpuSupplyPrice() != null) {
            // SKU 未配供货价: 退 SPU 聚合供货价, 记录日志便于运营补齐 SKU 价
            log.warn(StrUtil.format("SKU 供货价缺失, 退用 SPU 聚合供货价: skuId={}, spuId={}, 兜底供货价={}",
                    orderGoodsInfoVO.getSkuId(), orderGoodsInfoVO.getSpuId(), orderGoodsInfoVO.getSpuSupplyPrice()));
            return orderGoodsInfoVO.getSpuSupplyPrice();
        }
        log.error(StrUtil.format("SKU 与 SPU 供货价均缺失, 拦截下单: skuId={}, spuId={}",
                orderGoodsInfoVO.getSkuId(), orderGoodsInfoVO.getSpuId()));
        ThrowsException.exception(BaseErrorCode.PARAM, "商品供货价缺失, 无法下单, skuId=" + orderGoodsInfoVO.getSkuId());
        return null;
    }

    private SkuOrderVO buildSkuOrder(StoreGoodsDetailRpcVO orderGoodsInfoVO, String orderNo,
                                     ChannelNowServiceFeeRes channelNowServiceFee,
                                     SettleEnum.Type settleOrderType, LocalDateTime time) {

        SkuOrderVO skuOrder = new SkuOrderVO();
        skuOrder.setOrderNo(orderNo);
        Long spuId = resolveSpuId(orderGoodsInfoVO);
        skuOrder.setSpuId(spuId);
        // 门店SPU: 规格行 goodsId 指向商品级铺货行(dataType=0)主键, 商品级行回落平台 spuId
        skuOrder.setStoreSpuId(orderGoodsInfoVO.getGoodsId() != null ? orderGoodsInfoVO.getGoodsId() : spuId);
        skuOrder.setStoreId(orderGoodsInfoVO.getStoreId());
        // 金额(运费默认 ZERO, 同 spu 首个 sku 由外层回填)
        OrderAmountVO amount = OrderAmountVO.init();
        Integer bugNum = orderGoodsInfoVO.getBugNum();
        ThrowsException.isTrue(bugNum == null || bugNum <= 0, BaseErrorCode.PARAM, "购买数量非法, skuId=" + orderGoodsInfoVO.getSkuId());
        // 供货单价(96-R3): SKU 供货价 -> SPU 聚合供货价兜底 -> 显式报错, 严禁用建议零售价冒充供货价
        Money supplierUnitPrice = resolveSupplierUnitPrice(orderGoodsInfoVO);
        amount.setGoodsAmount(orderGoodsInfoVO.getSupplierPrice().multiply(bugNum));
        // 供应商货款 = 供货单价 × 数量; 运费单列 freightAmount, 结算单按 goodsAmount + freightAmount 计
        amount.setSupplierAmount(supplierUnitPrice.multiply(bugNum));
        amount.setStoreAmount(orderGoodsInfoVO.getSellPrice().multiply(bugNum));
        skuOrder.setAmount(amount);
        skuOrder.buildServiceChange(channelNowServiceFee);

        // SKU 快照
        OrderSkuInfo skuInfo = new OrderSkuInfo();
        skuInfo.setId(orderGoodsInfoVO.getSkuId());
        skuInfo.setName(orderGoodsInfoVO.getSkuName());
        skuInfo.setImg(orderGoodsInfoVO.getSkuImg());
        // 落库走 JSON 数组串 (json 列), saleAttribute 是展示拼接串, 直落会被 RawJsonStringTypeHandler quote
        skuInfo.setSaleAttribute(orderGoodsInfoVO.getSaleAttributeJson());
        skuInfo.setSupplierPrice(supplierUnitPrice);
        skuInfo.setSalePrice(orderGoodsInfoVO.getSupplierPrice());
        skuInfo.setStorePrice(orderGoodsInfoVO.getSellPrice());
        skuInfo.setWeight(orderGoodsInfoVO.getWeight());
        skuInfo.setVolume(orderGoodsInfoVO.getVolume());
        skuInfo.setOutId(StrUtil.isEmpty(orderGoodsInfoVO.getOutSkuId()) ? "0" : orderGoodsInfoVO.getOutSkuId());
        skuOrder.setSkuInfo(skuInfo);

        // SPU 快照
        OrderSpuInfo spuInfo = new OrderSpuInfo();
        spuInfo.setId(String.valueOf(spuId));
        spuInfo.setName(orderGoodsInfoVO.getSpuName());
        spuInfo.setSupplierId(orderGoodsInfoVO.getSupplierId() != null ? orderGoodsInfoVO.getSupplierId() : 2L);
        spuInfo.setImg(orderGoodsInfoVO.getSpuImg());
        spuInfo.setChannelType(orderGoodsInfoVO.getChannelType());
        spuInfo.setSupplierPrice(orderGoodsInfoVO.getSpuSupplyPrice());
        spuInfo.setOutId(orderGoodsInfoVO.getOutSpuId());
        skuOrder.setSpuInfo(spuInfo);

        skuOrder.setOrderState(OrderEnum.State.NEW);
        skuOrder.setOrderStateLog(List.of(OrderEnum.State.NEW));
        // supplierId: 优先取 spu.account_id, 货盘数据为空时兜底为 2(hdh)
        skuOrder.setSupplierId(spuInfo.getSupplierId());
        skuOrder.setSkuId(orderGoodsInfoVO.getSkuId());
        skuOrder.setStoreSkuId(orderGoodsInfoVO.getId());
        skuOrder.setCount(orderGoodsInfoVO.getBugNum());
        skuOrder.setDeliverCount(0);
        skuOrder.setRefundedCount(0);
        skuOrder.setRefundingCount(0);
        skuOrder.setSettleOrderType(settleOrderType);
        skuOrder.setCreateTime(time);
        return skuOrder;
    }

    /**
     * 交易单上下文与扩展信息回填
     *
     * <p>命令字段、金额汇总与首个 sku 派生字段由 {@link OrderDTO#init} 完成, 此处只补请求上下文与 orderExt</p>
     */
    private void fillOrderContext(OrderDTO order, OrderGoodsCheckV2Res data) {
        order.setOrderStateLog(List.of(OrderEnum.State.NEW));
        order.setMemberId(SecurityUtils.getAccountId());
        order.setCloseTime(LocalDateTime.now().plusMinutes(30));
        OrderExt orderExt = new OrderExt();

        //查门店信息
        List<StoreRPCVO> storeRPCVOS = goodsApi.batchQueryStoreInfo(Collections.singletonList(order.getStoreId()));
        if (CollUtil.isNotEmpty(storeRPCVOS)) {
            StoreRPCVO storeRPCVO = storeRPCVOS.get(0);
            orderExt.setStoreHead(storeRPCVO.getLogo());
            orderExt.setStoreName(storeRPCVO.getName());
        }
        // 商品快照与原 orderSnapVO 合并入 orderExt
        orderExt.setLocalGoods(data.getLocalGoods());
        orderExt.setOutGoods(data.getOutGoods());
        AccountInfo member = SecurityUtils.getInfo();
        orderExt.setMemberName(member.getNickname());
        orderExt.setMemberPhone(member.getPhone());
        orderExt.setMemberHead(member.getHead());
        order.setOrderExt(orderExt);
        order.setRefund(CommonEnum.YesOrNo.NO);
    }

    /**
     * 计算SKU可发货数量
     *
     * @param res 已发货信息
     * @return 可发数 = 购买数 - 已发 - 售后中 - 已退
     */
    private int calculateAvailableCount(AlreadyDeliverRes res) {
        int refunding = ObjectUtil.defaultIfNull(res.getRefundingCount(), 0);
        int refunded = ObjectUtil.defaultIfNull(res.getRefundedCount(), 0);
        return res.getCount() - res.getDeliverCount() - refunding - refunded;
    }
}
