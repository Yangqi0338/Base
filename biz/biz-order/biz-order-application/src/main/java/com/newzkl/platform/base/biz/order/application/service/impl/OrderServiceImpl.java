package com.newzkl.platform.base.biz.order.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.exceptions.ExceptionUtil;
import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.*;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.service.*;
import com.newzkl.platform.base.biz.order.domain.spi.ThirdPartyOrderProcessor;
import com.newzkl.platform.base.biz.order.model.dto.*;
import com.newzkl.platform.base.biz.order.model.enums.SettleOrderNodeEnum;
import com.newzkl.platform.base.biz.order.model.req.*;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.res.CompleteSkuOrderRes;
import com.newzkl.platform.base.biz.order.model.res.DeliverRes;
import com.newzkl.platform.base.biz.order.model.res.ReceiveSkuOrderRes;
import com.newzkl.platform.base.common.ddd.facade.GoodsVO;
import com.newzkl.platform.base.common.ddd.facade.OrderGoodsCheckReq;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderSkuVO;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.utils.BizUtil;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.BalancePayReq;
import com.newzkl.platform.base.common.ddd.facade.BalancePayResult;
import com.newzkl.platform.base.common.ddd.facade.ChannelNowServiceFeeRes;
import com.newzkl.platform.base.common.ddd.facade.ThirdPartyOrderResult;
import com.newzkl.platform.base.common.ddd.model.constant.OrderErrorCode;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 订单应用服务实现
 *
 * @author muc_fang
 * @description: 订单应用服务实现
 * @date
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderDomain orderDomain;

    private final OrderRepository orderRepository;
    private final RefundRepository refundRepository;
    private final ChannelApi channelApi;

    private final PayApi payApi;

    private final SettleDomain settleDomain;

    private final LocalMessageApi localMessageApi;

    private final GoodsApi goodsApi;
    private final SupplierApi supplierApi;
    private final StoreAccountApi storeAccountApi;

    // D9 fix: 加事务保证收货+结算原子性, 避免收货成功但结算失败导致数据不一致
    @Transactional(rollbackFor = Exception.class)
    @Override
    public void receiveSkuOrder(String orderNo, List<String> skuOrderNoList) {
        // 收货
        ReceiveSkuOrderRes receiveSkuOrderRes = orderDomain.receiveSkuOrder(orderNo, skuOrderNoList);
        // 结算节点: 生成/更新 settle_order + settle_order_item, 并按归属日期 append 结算单
        List<SkuOrderVO> waitSettlementOrder = receiveSkuOrderRes.getWaitSettlementOrder();
        if (ObjectUtil.isNotEmpty(waitSettlementOrder)) {
            settleDomain.saveSettleOrderOnNode(buildSettleNodeCommand(orderNo, waitSettlementOrder,
                    SettleOrderNodeEnum.RECEIVE, waitSettlementOrder.get(0).getSettleOrderType()));
        }
    }

    // D9 fix: 加事务保证完成+结算原子性
    @Transactional(rollbackFor = Exception.class)
    @Override
    public void completeSkuOrder(String orderNo, List<String> skuOrderNoList) {
        // 完成
        CompleteSkuOrderRes completeSkuOrderRes = orderDomain.completeSkuOrder(orderNo, skuOrderNoList);
        // 结算节点: 完成即结 / 完成后N天在此确定归属结算日
        List<SkuOrderDTO> waitSettlementOrder = completeSkuOrderRes.getWaitSettlementOrder();
        if (ObjectUtil.isNotEmpty(waitSettlementOrder)) {
            SettleOrderNodeCommand command = new SettleOrderNodeCommand();
            command.setOrderNo(orderNo);
            command.setSupplierId(waitSettlementOrder.get(0).getSupplierId());
            command.setNode(SettleOrderNodeEnum.COMPLETE);
            command.setNodeTime(LocalDateTime.now());
            command.setSettleType(completeSkuOrderRes.getSettleType());
            List<SettleOrderItemCommand> items = new ArrayList<>();
            for (SkuOrderDTO skuOrder : waitSettlementOrder) {
                SettleOrderItemCommand item = new SettleOrderItemCommand();
                item.setSkuOrderId(skuOrder.getId());
                item.setSkuOrderNo(skuOrder.getSkuOrderNo());
                item.setSpuId(skuOrder.getSpuId());
                item.setSkuId(skuOrder.getSkuId());
                item.setSkuCount(skuOrder.getCount());
                item.setItemSource(0);
                if (skuOrder.getAmount() != null) {
                    item.setGoodsAmount(skuOrder.getAmount().getSupplierAmount());
                    item.setSettleMoney(skuOrder.getAmount().getSupplierAmount());
                }
                if (skuOrder.getSkuInfo() != null) {
                    item.setSkuName(skuOrder.getSkuInfo().getName());
                    item.setSkuAttr(skuOrder.getSkuInfo().getSaleAttribute());
                    item.setUnitPrice(skuOrder.getSkuInfo().getSupplierPrice());
                }
                if (skuOrder.getSpuInfo() != null) {
                    item.setSpuName(skuOrder.getSpuInfo().getName());
                    item.setSpuImg(skuOrder.getSpuInfo().getImg());
                }
                items.add(item);
            }
            command.setItems(items);
            settleDomain.saveSettleOrderOnNode(command);
        }
    }

    /**
     * 构造订单结算节点入参 (商品明细)
     *
     * @param orderNo     交易单号
     * @param skuOrderList SKU 订单列表
     * @param node        触发节点
     * @param settleType  结算类型快照 (可空)
     * @return 节点入参
     */
    private SettleOrderNodeCommand buildSettleNodeCommand(String orderNo, List<SkuOrderVO> skuOrderList,
                                                          SettleOrderNodeEnum node, EarningsEnum.SettleType settleType) {
        SettleOrderNodeCommand command = new SettleOrderNodeCommand();
        command.setOrderNo(orderNo);
        command.setSupplierId(skuOrderList.get(0).getSupplierId());
        command.setNode(node);
        command.setNodeTime(LocalDateTime.now());
        command.setSettleType(settleType);
        command.setItems(buildSettleGoodsItems(skuOrderList));
        return command;
    }

    /**
     * 构造商品结算明细入参
     *
     * @param skuOrderList SKU 订单列表
     * @return 商品明细入参
     */
    private List<SettleOrderItemCommand> buildSettleGoodsItems(List<SkuOrderVO> skuOrderList) {
        List<SettleOrderItemCommand> items = new ArrayList<>();
        for (SkuOrderVO skuOrder : skuOrderList) {
            SettleOrderItemCommand item = new SettleOrderItemCommand();
            item.setSkuOrderId(skuOrder.getId());
            item.setSkuOrderNo(skuOrder.getSkuOrderNo());
            item.setSpuId(skuOrder.getSpuId());
            item.setSkuId(skuOrder.getSkuId());
            item.setSkuCount(skuOrder.getCount());
            item.setItemSource(0);
            OrderAmountVO amount = skuOrder.getAmount();
            if (amount != null) {
                item.setGoodsAmount(amount.getSupplierAmount());
                item.setSettleMoney(amount.getSupplierAmount());
            }
            if (skuOrder.getSkuInfo() != null) {
                item.setSkuName(skuOrder.getSkuInfo().getName());
                item.setSkuAttr(skuOrder.getSkuInfo().getSaleAttribute());
                item.setUnitPrice(skuOrder.getSkuInfo().getSupplierPrice());
                if (StrUtil.isBlank(item.getSpuImg())) {
                    item.setSpuImg(skuOrder.getSkuInfo().getImg());
                }
            }
            if (skuOrder.getSpuInfo() != null) {
                item.setSpuName(skuOrder.getSpuInfo().getName());
                item.setSpuImg(skuOrder.getSpuInfo().getImg());
            }
            items.add(item);
        }
        return items;
    }

    @Override
    public Long channelRealOrderFreight(OrderCreateCommand orderCreateCommand) {
        // 1、获取用户信息 包含渠道商id、运营商id
        // 2、获取商品信息、校验商品状态、库存并返回运费
        List<OrderItemCommand> orderGoodsList = orderCreateCommand.getOrderGoodsList();
        List<GoodsVO> goodsList = buildGoodsVO(orderGoodsList);
        PlatformResult<OrderGoodsCheckV2Res> result = goodsApi.orderCheck(buildOrderGoodsCheckReq(orderCreateCommand, new MemberOrderCreateCommand()), goodsList);
        Map<Long, Money> goodsFreight = result.getData().getGoodsFreight();
        return goodsFreight.values().stream().mapToLong(Money::getCent).sum();
    }

    public List<GoodsVO> buildGoodsVO(List<OrderItemCommand> orderGoodsList) {
        List<GoodsVO> goodsList = new ArrayList<>();
        orderGoodsList.forEach(x -> {
            GoodsVO goodsVO = new GoodsVO();
            goodsVO.setSkuId(x.getSkuId());
            goodsVO.setNum(x.getCount());
            goodsList.add(goodsVO);
        });
        return goodsList;
    }

    public OrderGoodsCheckReq buildOrderGoodsCheckReq(OrderCreateCommand orderCreateCommand, MemberOrderCreateCommand memberOrderCreateCommand) {
        OrderGoodsCheckReq req = new OrderGoodsCheckReq();
        req.setChannelId(orderCreateCommand.getChannelId());
        req.setStoreId(memberOrderCreateCommand.getStoreId());
        com.newzkl.platform.base.common.ddd.model.vo.ShipVO shipVO = orderCreateCommand.getShipVO();
        req.setShipAreaCode(shipVO.getShipAreaCode());
        req.setShipCityCode(shipVO.getShipCityCode());
        req.setShipProvinceCode(shipVO.getShipProvinceCode());
        req.setShipAddress(shipVO.getShipArea());
        return req;
    }

    @Override
    public void orderDirectPay(String orderNo) {
        OrderRes orderRes = orderDomain.orderAggVO(orderNo);
        // 仅 C 端待付款订单可直接支付
        BizUtil.checkInState(Collections.singletonList(OrderEnum.State.MEMBER_WAIT_PAY.getCode()), orderRes.getOrderState().getCode(), OrderErrorCode.STATE_ERROR);
        if (OrderEnum.OrderType.MEMBER != orderRes.getOrderType()) {
            ThrowsException.exception(BaseErrorCode.PARAM, "只有C端订单才能直接支付");
        }
        doMemberPaySuccess(orderRes);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deliverCreate(DeliverCommand deliverCommand) {
        //发货
        DeliverRes deliverRes = orderDomain.deliverCreate(deliverCommand);
        OrderVO orderVO = deliverRes.getOrderVO();
        //发货开发者通知
        if (StrUtil.isNotBlank(orderVO.getOutOrderNo())) {
            localMessageApi.orderDelivery(orderVO, deliverCommand);
        }
        //结算运费: 运费归供应商 (发货垫付), 落 settle_order_item(source=1 运费)
        if (!settleDomain.hasFreightSettled(orderVO.getOrderNo()) && orderVO.getSupplierId() != null && orderVO.getSupplierId() > 100L) {
            Money freightAmount = orderVO.getAmount() == null ? null : orderVO.getAmount().getFreightAmount();
            if (freightAmount != null && !freightAmount.isZero()) {
                SettleOrderItemCommand freightItem = new SettleOrderItemCommand();
                freightItem.setSpuId(orderVO.getSpuId());
                freightItem.setItemSource(1);
                freightItem.setSkuCount(1);
                freightItem.setFreightAmount(freightAmount);
                freightItem.setSettleMoney(freightAmount);
                SettleOrderNodeCommand settleCommand = new SettleOrderNodeCommand();
                settleCommand.setOrderNo(orderVO.getOrderNo());
                settleCommand.setSupplierId(orderVO.getSupplierId());
                settleCommand.setNode(SettleOrderNodeEnum.DELIVER);
                settleCommand.setNodeTime(LocalDateTime.now());
                settleCommand.setSettleType(supplierApi.settleOrderType(orderVO.getSupplierId()));
                settleCommand.setItems(Collections.singletonList(freightItem));
                settleDomain.saveSettleOrderOnNode(settleCommand);
            }
            // 发货只结算运费, 不能把 sku 的 settleSendState 置 YES:
            // 收货/完成节点还要按该标记判断是否结算货款, 提前置位会让货款结算被跳过
        }
        localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(orderVO), orderVO.getOrderState(), OrderEnum.State.WAIT_RECEIVE, SecurityUtils.getAccountId(), SecurityUtils.getIdentity());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void fullDeliver(List<FullDeliverExcelVO> lst) {
        for (FullDeliverExcelVO fullDeliverExcelVO : lst) {
            DeliverCommand deliverCommand = TransferUtils.transfer(fullDeliverExcelVO, fullDeliverExcelVO1 -> {
                DeliverCommand deliverCommand1 = new DeliverCommand();
                deliverCommand1.setOrderNo(fullDeliverExcelVO1.getOrderNo());
                deliverCommand1.setExpressCompanyName(fullDeliverExcelVO1.getExpressCompanyName());
                deliverCommand1.setExpressNo(fullDeliverExcelVO1.getExpressNo());
                deliverCommand1.setDeliverItemCommandList(null);
                return deliverCommand1;
            });
            deliverCreate(deliverCommand);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void splitDeliver(List<SplitDeliverExcelVO> lst) {
        for (SplitDeliverExcelVO splitDeliverExcelVO : lst) {
            DeliverCommand deliverCommand = TransferUtils.transfer(splitDeliverExcelVO, item -> {
                DeliverCommand deliverCommand1 = new DeliverCommand();
                deliverCommand1.setOrderNo(item.getOrderNo());
                deliverCommand1.setExpressCompanyName(item.getExpressCompanyName());
                deliverCommand1.setExpressNo(item.getExpressNo());
                DeliverItemCommand deliverItemCommand = new DeliverItemCommand();
                deliverItemCommand.setSkuId(Long.valueOf(item.getSkuId()));
                deliverCommand1.setDeliverItemCommandList(Collections.singletonList(deliverItemCommand));
                return deliverCommand1;
            });
            deliverCreate(deliverCommand);
        }
    }

    @Override
    public void closeOrder(String orderNo) {
        OrderQuery query = new OrderQuery();
        query.setOrderNo(orderNo);
        OrderRes orderRes = orderDomain.orderAggVO(orderNo);
        if (Objects.isNull(orderRes)) {
            log.error("超时关单，发现订单不存在:{}", orderNo);
            return;
        }
        Set<OrderEnum.State> allowModifyStates = OrderEnum.State.getMemberCancelOrderStates();
        if (!allowModifyStates.contains(orderRes.getOrderState())) {
            log.info("超时关单，订单状态已流转，不允许修改:{}", orderNo);
            return;
        }
        //关闭原因, SpuOrder 层折叠后直接落交易单扩展
        OrderExt orderExt = Optional.ofNullable(orderRes.getOrderExt()).orElseGet(OrderExt::new);
        orderExt.setCancelReason("超时未支付关闭");
        orderExt.setCloseReason("买家超时未支付订单关闭");
        orderDomain.batchUpdateOrderState(Collections.singletonList(orderNo), orderRes.getOrderState(), OrderEnum.State.CLOSE, orderExt);
        localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(orderRes), orderRes.getOrderState(), OrderEnum.State.CLOSE, AccountEnum.Identity.PLATFORM.getCode(), AccountEnum.Identity.PLATFORM);
    }

    public void doMemberPaySuccess(OrderRes orderRes) {
        if (orderRes.getAmount().getGoodsAmount().greaterThanZero()) {
            //如果选品金额大于0则进行渠道商支付
            BalancePayReq balancePayReq = getBalancePayReq(orderRes);
            BalancePayResult balancePayResult = payApi.balancePay(balancePayReq);
            if (BooleanUtil.isTrue(balancePayResult.isPayState())) {
                // 迁移: 原聚合根方法 orderAgg.channelPaySuccess(localMessageFacade, orderRepository) 平展到 application(去聚合根)
                channelPaySuccess(orderRes);
            } else {
                ThrowsException.exception(OrderErrorCode.AMOUNT_LESS, "支付失败");
            }
        } else {
            //支付成功
            allPaySuccess(orderRes);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void orderBalancePay(String... orderNoList) {
        orderBalancePay(null, null, orderNoList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void orderBalancePay(AccountEnum.Identity identity, Long channelId, String... orderNoList) {
        if (channelId != null) {
            for (String orderNo : orderNoList) {
                ensureChannelOwnsOrder(orderDomain.orderAggVO(orderNo), channelId);
            }
        }
        for (String orderNo : orderNoList) {
            OrderRes orderRes = orderDomain.orderAggVO(orderNo);
            //检查状态
            BizUtil.checkInState(Collections.singletonList(OrderEnum.State.CHANNEL_WAIT_PAY.getCode()), orderRes.getOrderState().getCode(), OrderErrorCode.STATE_ERROR);
            recalculateServiceAmount(orderRes);
            //扣减余额
            BalancePayReq balancePayReq = getBalancePayReq(orderRes);
            if (identity != null) {
                PurseEnum.User user = PurseEnum.User.getByRole(identity);
                balancePayReq.setAccountType(user);
            }
            BalancePayResult balancePayResult = payApi.balancePay(balancePayReq);
            if (BooleanUtil.isTrue(balancePayResult.isPayState())) {
                allPaySuccess(orderRes);
            } else {
                ThrowsException.exception(OrderErrorCode.AMOUNT_LESS);
            }
        }
    }

    static void ensureChannelOwnsOrder(OrderRes orderRes, Long channelId) {
        if (!Objects.equals(orderRes.getChannelId(), channelId)) {
            throw new PlatformException(BaseErrorCode.NO_AUTH);
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void storeAccountPay(Long orderId) {
        OrderQuery query = new OrderQuery();
        query.setId(orderId);
        OrderRes orderRes = orderDomain.orderAggVO(query);
        if (orderRes == null || orderRes.getStoreId() == null || orderRes.getMemberId() == null) {
            log.info("门店客户支付事件跳过: 订单无门店或会员, 订单ID: {}", orderId);
            return;
        }
        Money payAmount = orderRes.getAmount() == null ? null : orderRes.getAmount().getPayAmount();
        storeAccountApi.storeAccountPay(orderRes.getStoreId(), orderRes.getMemberId(),
                payAmount == null ? Money.ZERO : payAmount);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void orderBalancePay(Long... orderIdList) {
        for (Long orderId : orderIdList) {
            OrderQuery query = new OrderQuery();
            query.setId(orderId);
            OrderRes orderRes = orderDomain.orderAggVO(query);
            //检查状态
            BizUtil.checkInState(Collections.singletonList(OrderEnum.State.CHANNEL_WAIT_PAY.getCode()), orderRes.getOrderState().getCode(), OrderErrorCode.STATE_ERROR);
            recalculateServiceAmount(orderRes);
            //扣减余额
            BalancePayReq balancePayReq = getBalancePayReq(orderRes);
            BalancePayResult balancePayResult = payApi.balancePay(balancePayReq);
            if (BooleanUtil.isTrue(balancePayResult.isPayState())) {
                allPaySuccess(orderRes);
            } else {
                ThrowsException.exception(OrderErrorCode.AMOUNT_LESS);
            }
        }
    }

    public void recalculateServiceAmount(OrderRes orderRes) {
        // 重新计算服务费
        List<SkuOrderVO> skuOrderList = orderRes.getSkuOrderList();

        ChannelNowServiceFeeRes channelNowServiceFee = channelApi.queryNowServiceFee(orderRes.getChannelId());
        skuOrderList.forEach(skuOrder -> skuOrder.buildServiceChange(channelNowServiceFee));

        Money newServiceAmount = skuOrderList.stream()
                .map(it -> it.getAmount() == null || it.getAmount().getServiceAmount() == null
                        ? Money.ZERO : it.getAmount().getServiceAmount())
                .reduce(Money.ZERO, (a, b) -> a.add(b));
        // 服务费只影响渠道商应付; 会员订单金额(totalAmount)不含服务费, 不随之变动
        OrderAmountVO orderAmount = orderRes.getAmount();
        orderAmount.setServiceAmount(newServiceAmount);
        orderAmount.refreshChannelPayAmount();

        orderDomain.orderAggSave(orderRes);
    }

    /**
     * 全部支付成功
     */
    public void allPaySuccess(OrderRes orderRes) {
        // 状态修改
        String orderNo = orderRes.getOrderNo();
        // 支付时刻: 同一时刻既落 payTime 也作事件业务时间, 保证月/日归档归属一致
        LocalDateTime paidAt = LocalDateTime.now();

        OrderDTO orderEdit = new OrderDTO();
        orderEdit.setId(orderRes.getId());
        orderEdit.setPayTime(paidAt);
        orderRepository.orderSave(orderEdit);
        int count = orderRepository.batchUpdateOrderState(Arrays.asList(orderNo), OrderEnum.State.CHANNEL_WAIT_PAY, OrderEnum.State.SENDING, null);
        if (count < 1) {
            ThrowsException.exception(BaseErrorCode.REPEAT);
        }

        orderRepository.batchUpdateSkuOrderState(Arrays.asList(orderNo), OrderEnum.State.CHANNEL_WAIT_PAY, OrderEnum.State.SENDING);
        // 1、扣减库存
        OrderExt orderExt = orderRes.getOrderExt();

        // 2、请求第三方下单
        List<OrderSkuVO> outGoods = orderExt != null ? orderExt.getOutGoods() : null;
        if (!CollUtil.isEmpty(outGoods)) {
            // 执行下单
            OrderDTO dto = TransferUtils.transfer(orderRes, OrderDTO.class);
            ThirdPartyOrderResult result = ThirdPartyOrderProcessor.find().create(outGoods, dto);
            System.out.println(result);
        }


        // 订单商品售出事件: 整单一条消息(订单头 + 全部 SKU 行), 维度取值交订阅方自行归集
        localMessageApi.publishOrderGoodsSold(orderRes, paidAt);
        // 结算节点: 支付成功建/更新待结算订单容器 (金额明细在发货/收货/完成节点补录)
        savePaidSettleNode(orderRes, paidAt);
    }

    /**
     * 支付成功结算节点: 建/更新 settle_order 容器
     *
     * @param orderRes 订单聚合
     * @param paidAt   支付时间
     */
    private void savePaidSettleNode(OrderRes orderRes, LocalDateTime paidAt) {
        if (orderRes.getSupplierId() == null) {
            return;
        }
        SettleOrderNodeCommand command = new SettleOrderNodeCommand();
        command.setOrderNo(orderRes.getOrderNo());
        command.setSupplierId(orderRes.getSupplierId());
        command.setNode(SettleOrderNodeEnum.PAID);
        command.setNodeTime(paidAt);
        settleDomain.saveSettleOrderOnNode(command);
    }

    /**
     * 渠道商支付成功
     */
    public void channelPaySuccess(OrderRes orderRes) {
        // 状态修改
        int count = orderRepository.batchUpdateOrderState(Collections.singletonList(orderRes.getOrderNo()), OrderEnum.State.CHANNEL_WAIT_PAY, OrderEnum.State.SENDING, orderRes.getOrderExt());
        if (count < 1) {
            ThrowsException.exception(BaseErrorCode.REPEAT);
        }
        orderRepository.batchUpdateSkuOrderState(Collections.singletonList(orderRes.getOrderNo()), null, OrderEnum.State.SENDING);
        // 结算节点: 支付成功建/更新待结算订单容器
        savePaidSettleNode(orderRes, LocalDateTime.now());
    }

    private BalancePayReq getBalancePayReq(OrderRes order) {
        BalancePayReq balancePayReq = new BalancePayReq();
        balancePayReq.setAccountId(order.getChannelId());
        balancePayReq.setMemberId(order.getMemberId());
        balancePayReq.setAccountType(PurseEnum.User.CHANNEL);
        // 渠道商下单扣采购金, 科目必须显式传(BalancePayReq 已撤销默认值)
        balancePayReq.setPurseType(PurseEnum.Type.PURCHASE);
        // 渠道商扣款额 = 渠道商应付(采购价 + 服务费 + 运费 - 优惠), 非会员订单金额 totalAmount
        balancePayReq.setPayAmount(order.getAmount().getChannelPayAmount());
        balancePayReq.setGoodsAmount(order.getAmount().getGoodsAmount());
        balancePayReq.setOrderNo(order.getOrderNo());
        balancePayReq.setOrderInfo("交易单信息:" + JSONObject.toJSONString(order));
        return balancePayReq;
    }

    @Override
    public List<OrderStateCountVO> countOrderState(OrderQuery orderQuery) {
        // 各状态数量: 库内状态计数 + 退款中(退款表单独统计) 并入
        Map<OrderEnum.State, Integer> countMap = orderRepository.stateCountMap(orderQuery);

        // 按枚举全量输出, 未命中的状态兜底 0
        return Arrays.stream(OrderEnum.State.values())
                .map(state -> {
                    OrderStateCountVO orderStateCountVO = new OrderStateCountVO();
                    orderStateCountVO.setOrderState(state);
                    orderStateCountVO.setCount(countMap.getOrDefault(state, 0));
                    return orderStateCountVO;
                })
                .toList();
    }
}
