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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * @author muc_fang
 * @Description:
 * @date 2024/3/129:45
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

    @Override
    public void receiveSkuOrder(String orderNo, List<String> skuOrderNoList) {
        // 收货
        ReceiveSkuOrderRes receiveSkuOrderRes = orderDomain.receiveSkuOrder(orderNo, skuOrderNoList);
        // 结算
        if (ObjectUtil.isNotEmpty(receiveSkuOrderRes.getWaitSettlementOrder())) {
            List<SettleOrderWaitCommand> commandList = TransferUtils.transfers(receiveSkuOrderRes.getWaitSettlementOrder(), SettleOrderWaitCommand::new, (c, v) -> {
                v.setSkuOrderId(c.getId());
                v.setOrderMoney(c.getSupplierAmount());
                v.setSkuCount(c.getCount());
                v.setType(0);
            });
            settleDomain.settleOrderWaitSave(commandList, EarningsEnum.SettleType.ORDER_SUCCESS);
        }
    }

    @Override
    public void completeSkuOrder(String orderNo, List<String> skuOrderNoList) {
        // 完成
        CompleteSkuOrderRes completeSkuOrderRes = orderDomain.completeSkuOrder(orderNo, skuOrderNoList);
        // 结算
        if (ObjectUtil.isNotEmpty(completeSkuOrderRes.getWaitSettlementOrder())) {
            List<SettleOrderWaitCommand> commandList = TransferUtils.transfers(completeSkuOrderRes.getWaitSettlementOrder(), SettleOrderWaitCommand::new, (c, v) -> {
                v.setSkuOrderId(c.getId());
                v.setOrderMoney(c.getSupplierAmount());
                v.setSkuCount(c.getCount());
                v.setType(0);
            });
            settleDomain.settleOrderWaitSave(commandList, completeSkuOrderRes.getSettleType());
        }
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
        OrderAgg orderAgg = orderDomain.orderAgg(orderNo);
        // 仅 C 端待付款订单可直接支付
        BizUtil.checkInState(Collections.singletonList(OrderEnum.State.MEMBER_WAIT_PAY.getCode()), orderAgg.getOrder().getOrderState().getCode(), OrderErrorCode.STATE_ERROR);
        if (OrderEnum.OrderType.MEMBER != orderAgg.getOrder().getOrderType()) {
            ThrowsException.exception(BaseErrorCode.PARAM, "只有C端订单才能直接支付");
        }
        doMemberPaySuccess(orderAgg);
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
        //结算运费
        if (CommonEnum.YesOrNo.NO == orderVO.getSettleSendState() && orderVO.getSupplierId() != null && orderVO.getSupplierId() > 100L) {
            FreightSettleOrderWaitCommand freightSettleOrderWaitCommand = new FreightSettleOrderWaitCommand();
            freightSettleOrderWaitCommand.setOrderNo(orderVO.getOrderNo());
            freightSettleOrderWaitCommand.setSpuId(orderVO.getSpuId());
            freightSettleOrderWaitCommand.setSupplierId(orderVO.getSupplierId());
            freightSettleOrderWaitCommand.setAmount(orderVO.getFreightAmount());
            if (!freightSettleOrderWaitCommand.getAmount().isZero()) {
                settleDomain.freightSettleOrderWaitSave(Collections.singletonList(freightSettleOrderWaitCommand),
                        orderRepository.settleOrderType(orderVO.getSupplierId()));
            }
            // SpuOrder 层折叠: 结算发送状态下沉到 sku 级, 按交易单批量置位
            SkuOrderQuery skuOrderQuery = new SkuOrderQuery();
            skuOrderQuery.setOrderNo(orderVO.getOrderNo());
            SkuOrderDTO skuEdit = new SkuOrderDTO();
            skuEdit.setSettleSendState(CommonEnum.YesOrNo.YES);
            orderRepository.skuOrderSave(skuEdit, skuOrderQuery);
        }
        OrderDTO order = TransferUtils.transfer(orderVO, OrderDTO.class);
        localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(order), order.getOrderState(), OrderEnum.State.WAIT_RECEIVE, SecurityUtils.getAccountId(), SecurityUtils.getIdentity());
    }

    @Override
    public ExcelErrorVO fullDeliver(List<FullDeliverExcelVO> lst) {
        ExcelErrorVO errorVO = new ExcelErrorVO(lst.size());
        for (int i = 0; i < lst.size(); i++) {
            FullDeliverExcelVO fullDeliverExcelVO = lst.get(i);
            try {
                DeliverCommand deliverCommand = TransferUtils.transfer(fullDeliverExcelVO, fullDeliverExcelVO1 -> {
                    DeliverCommand deliverCommand1 = new DeliverCommand();
                    deliverCommand1.setOrderNo(fullDeliverExcelVO1.getOrderNo());
                    deliverCommand1.setExpressCompanyName(fullDeliverExcelVO1.getExpressCompanyName());
                    deliverCommand1.setExpressNo(fullDeliverExcelVO1.getExpressNo());
                    deliverCommand1.setDeliverItemCommandList(null);
                    return deliverCommand1;
                });
                deliverCreate(deliverCommand);
            } catch (PlatformException e) {
                errorVO.addError(i + 2, e.getMessage());
            } catch (NumberFormatException e1) {
                errorVO.addError(i + 2, "存在格式错误, 需为数字");
            } catch (Exception e2) {
                errorVO.addError(i + 2, ExceptionUtil.getMessage(e2));
            }
        }
        return errorVO;
    }

    @Override
    public ExcelErrorVO splitDeliver(List<SplitDeliverExcelVO> lst) {
        ExcelErrorVO errorVO = new ExcelErrorVO(lst.size());
        for (int i = 0; i < lst.size(); i++) {
            SplitDeliverExcelVO splitDeliverExcelVO = lst.get(i);
            try {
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
            } catch (PlatformException e) {
                errorVO.addError(i + 2, e.getMessage());
            } catch (NumberFormatException e1) {
                errorVO.addError(i + 2, "存在格式错误, 需为数字");
            } catch (Exception e2) {
                errorVO.addError(i + 2, ExceptionUtil.getMessage(e2));
            }
        }
        return errorVO;
    }

    @Override
    public void closeOrder(String orderNo) {
        OrderAgg orderAgg = orderDomain.orderAgg(orderNo);
        OrderDTO order = orderAgg.getOrder();
        if (Objects.isNull(order)) {
            log.error("超时关单，发现订单不存在:{}", orderNo);
            return;
        }
        Set<OrderEnum.State> allowModifyStates = OrderEnum.State.getMemberCancelOrderStates();
        if (!allowModifyStates.contains(order.getOrderState())) {
            log.info("超时关单，订单状态已流转，不允许修改:{}", orderNo);
            return;
        }
        //关闭原因, SpuOrder 层折叠后直接落交易单扩展
        OrderExt orderExt = Optional.ofNullable(order.getOrderExt()).orElseGet(OrderExt::new);
        orderExt.setCancelReason("超时未支付关闭");
        orderExt.setCloseReason("买家超时未支付订单关闭");
        orderDomain.batchUpdateOrderState(Collections.singletonList(orderNo), order.getOrderState(), OrderEnum.State.CLOSE, orderExt);
        localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(order), order.getOrderState(), OrderEnum.State.CLOSE, AccountEnum.Identity.PLATFORM.getCode(), AccountEnum.Identity.PLATFORM);
    }

    public void doMemberPaySuccess(OrderAgg orderAgg) {
        if (orderAgg.getOrder().getGoodsAmount().greaterThanZero()) {
            //如果选品金额大于0则进行渠道商支付
            OrderDTO order = orderAgg.getOrder();
            BalancePayReq balancePayReq = getBalancePayReq(order);
            BalancePayResult balancePayResult = payApi.balancePay(balancePayReq);
            if (BooleanUtil.isTrue(balancePayResult.isPayState())) {
                // 迁移: 原聚合根方法 orderAgg.channelPaySuccess(localMessageFacade, orderRepository) 平展到 application(去聚合根)
                channelPaySuccess(orderAgg);
            } else {
                ThrowsException.exception(OrderErrorCode.AMOUNT_LESS, "支付失败");
            }
        } else {
            //支付成功
            allPaySuccess(orderAgg);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void orderBalancePay(AccountEnum.Identity identity, String... orderNoList) {
        for (String orderNo : orderNoList) {
            OrderAgg orderAgg = orderDomain.orderAgg(orderNo);
            //检查状态
            BizUtil.checkInState(Collections.singletonList(OrderEnum.State.CHANNEL_WAIT_PAY.getCode()), orderAgg.getOrder().getOrderState().getCode(), OrderErrorCode.STATE_ERROR);
            recalculateServiceAmount(orderAgg);
            //扣减余额
            BalancePayReq balancePayReq = getBalancePayReq(orderAgg.getOrder());
            PurseEnum.User user = PurseEnum.User.getByRole(identity);
            balancePayReq.setAccountType(user);
            BalancePayResult balancePayResult = payApi.balancePay(balancePayReq);
            if (BooleanUtil.isTrue(balancePayResult.isPayState())) {
                allPaySuccess(orderAgg);
            } else {
                ThrowsException.exception(OrderErrorCode.AMOUNT_LESS);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void orderBalancePay(AccountEnum.Identity identity, Long... orderIdList) {
        for (Long orderId : orderIdList) {
            OrderAgg orderAgg = orderDomain.orderAgg(orderId);
            //检查状态
            BizUtil.checkInState(Collections.singletonList(OrderEnum.State.CHANNEL_WAIT_PAY.getCode()), orderAgg.getOrder().getOrderState().getCode(), OrderErrorCode.STATE_ERROR);
            recalculateServiceAmount(orderAgg);
            //扣减余额
            BalancePayReq balancePayReq = getBalancePayReq(orderAgg.getOrder());
            PurseEnum.User user = PurseEnum.User.getByRole(identity);
            balancePayReq.setAccountType(user);
            BalancePayResult balancePayResult = payApi.balancePay(balancePayReq);
            if (BooleanUtil.isTrue(balancePayResult.isPayState())) {
                allPaySuccess(orderAgg);
            } else {
                ThrowsException.exception(OrderErrorCode.AMOUNT_LESS);
            }
        }
    }

    public void recalculateServiceAmount(OrderAgg orderAgg) {
        // 重新计算服务费
        OrderDTO order = orderAgg.getOrder();
        List<SkuOrderDTO> skuOrderList = orderAgg.getSkuOrderList();

        ChannelNowServiceFeeRes channelNowServiceFee = channelApi.queryNowServiceFee(order.getChannelId());
        skuOrderList.forEach(skuOrder -> skuOrder.buildServiceChange(channelNowServiceFee));

        Money newServiceAmount = skuOrderList.stream().map(SkuOrderDTO::getTotalServiceChange).reduce(Money.ZERO, Money::add);
        Money diffAmount = order.getServiceAmount().subtract(newServiceAmount);
        order.setServiceAmount(newServiceAmount);
        order.setTotalAmount(Money.of(Math.max(0, order.getTotalAmount().subtract(diffAmount).getCent())));

        orderDomain.orderAggSave(orderAgg);
    }

    /**
     * 全部支付成功
     */
    public void allPaySuccess(OrderAgg orderAgg) {
        // 状态修改
        OrderDTO order = orderAgg.getOrder();
        String orderNo = order.getOrderNo();
        // 支付时刻: 同一时刻既落 payTime 也作事件业务时间, 保证月/日归档归属一致
        LocalDateTime paidAt = LocalDateTime.now();
        if (orderAgg.isInit()) {
            order.setOrderState(OrderEnum.State.SENDING);
            order.setOrderStateLog(OrderEnum.State.SENDING.getCodeStr());
            order.setPayTime(paidAt);
            for (SkuOrderDTO skuOrder : orderAgg.getSkuOrderList()) {
                skuOrder.setOrderState(OrderEnum.State.SENDING);
                skuOrder.setOrderStateLog(OrderEnum.State.SENDING.getCodeStr());
            }
        } else {
            OrderDTO orderEdit = new OrderDTO();
            orderEdit.setId(order.getId());
            orderEdit.setPayTime(paidAt);
            orderRepository.orderSave(orderEdit);
            int count = orderRepository.batchUpdateOrderState(Arrays.asList(orderNo), OrderEnum.State.CHANNEL_WAIT_PAY, OrderEnum.State.SENDING, null);
            if (count < 1) {
                ThrowsException.exception(BaseErrorCode.REPEAT);
            }

            orderRepository.batchUpdateSkuOrderState(Arrays.asList(orderNo), OrderEnum.State.CHANNEL_WAIT_PAY, OrderEnum.State.SENDING);
            // 1、扣减库存
            OrderExt orderExt = order.getOrderExt();

            // 2、请求第三方下单
            List<OrderSkuVO> outGoods = orderExt != null ? orderExt.getOutGoods() : null;
            if (!CollUtil.isEmpty(outGoods)) {
                // 执行下单
                ThirdPartyOrderResult result = ThirdPartyOrderProcessor.find().create(outGoods, order);
                System.out.println(result);
            }
        }

        // 供货订单支付成功事件: 按"订单 × 供应商"去重投递(同一供应商多 SKU 只投一条 → 订阅方 +1 即一单)
        if (CollUtil.isNotEmpty(orderAgg.getSkuOrderList())) {
            orderAgg.getSkuOrderList().stream()
                    .map(SkuOrderDTO::getSupplierId)
                    .filter(supplierId -> supplierId != null)
                    .distinct()
                    .forEach(supplierId ->
                            localMessageApi.publishSupplyOrderPaid(order.getId(), supplierId, paidAt));

            // 供货商品售出事件: 按"供应商 × SPU"投影(件数/供货额), 供 BI 统计商品销量与销售额
            localMessageApi.publishSupplyGoodsSold(order.getId(), orderAgg.getSkuOrderList(), paidAt);
        }
    }

    /**
     * 渠道商支付成功
     * 迁移: 原 OrderAgg.channelPaySuccess 聚合根方法平展到 application(去聚合根, 贫血模型)
     */
    public void channelPaySuccess(OrderAgg orderAgg) {
        OrderDTO order = orderAgg.getOrder();
        // 状态修改
        int count = orderRepository.batchUpdateOrderState(Collections.singletonList(order.getOrderNo()), OrderEnum.State.CHANNEL_WAIT_PAY, OrderEnum.State.SENDING, null);
        if (count < 1) {
            ThrowsException.exception(BaseErrorCode.REPEAT);
        }
        orderRepository.batchUpdateSkuOrderState(Collections.singletonList(order.getOrderNo()), null, OrderEnum.State.SENDING);
    }

    private BalancePayReq getBalancePayReq(OrderDTO order) {
        BalancePayReq balancePayReq = new BalancePayReq();
        balancePayReq.setAccountId(order.getChannelId());
        balancePayReq.setMemberId(order.getMemberId());
        balancePayReq.setAccountType(PurseEnum.User.CHANNEL);
        // 渠道商下单扣采购金, 科目必须显式传(BalancePayReq 已撤销默认值)
        balancePayReq.setPurseType(PurseEnum.Type.PURCHASE);
        balancePayReq.setPayAmount(order.getTotalAmount());
        balancePayReq.setGoodsAmount(order.getGoodsAmount());
        balancePayReq.setOrderNo(order.getOrderNo());
        balancePayReq.setOrderInfo("交易单信息:" + JSONObject.toJSONString(order));
        return balancePayReq;
    }

    @Override
    public List<OrderStateCountVO> countOrderState(OrderQuery orderQuery) {
        // 各状态数量: 库内状态计数 + 退款中(退款表单独统计) 并入
        Map<OrderEnum.State, Integer> countMap = orderRepository.stateCountMap(orderQuery);
        countMap.put(OrderEnum.State.REFUNDING, refundRepository.countTotalRefunding(orderQuery));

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
