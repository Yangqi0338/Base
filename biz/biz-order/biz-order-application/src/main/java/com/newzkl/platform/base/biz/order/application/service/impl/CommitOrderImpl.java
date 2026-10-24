package com.newzkl.platform.base.biz.order.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.order.application.service.CommitOrder;
import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.domain.service.ShipAddressDomain;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.enums.SettleOrderNodeEnum;
import com.newzkl.platform.base.biz.order.model.req.*;
import com.newzkl.platform.base.biz.order.model.res.OrderCreateRes;
import com.newzkl.platform.base.biz.order.model.res.ShipAddressRes;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.*;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author niu
 * @description:
 * @date 2024/5/7 10:25
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommitOrderImpl implements CommitOrder {


    private final OrderDomain orderDomain;
    private final OrderService orderService;
    private final GoodsApi goodsApi;
    private final PayApi orderPayApi;
    private final QueryService queryService;
    private final PurseApi accountPurseApi;
    private final OrderRepository orderRepository;
    private final ShipAddressDomain shipAddressDomain;
    private final LocalMessageApi localMessageApi;
    private final SettleDomain settleDomain;

    @Override
    public OrderCreateRes commitOrder(AccountEnum.Identity identity, OrderCreateCommand orderCreateCommand,
                                      MemberOrderCreateCommand memberOrderCreateCommand) {
        // 1、获取用户信息 包含渠道商id、运营商id
        // 2、获取商品信息、校验商品状态、库存并返回运费
        List<OrderItemCommand> orderGoodsList = orderCreateCommand.getOrderGoodsList();
        List<GoodsVO> goodsList = buildGoodsVO(orderGoodsList);
        PlatformResult<OrderGoodsCheckV2Res> result = goodsApi.orderCheck(buildOrderGoodsCheckReq(orderCreateCommand, memberOrderCreateCommand), goodsList);
        if (!result.isSuccess()) {
            throw new RuntimeException(result.getMessage());
        }
        // 3、根据货源拆分订单数据，若是外部供应链商品则异步请求运费
        OrderGoodsCheckV2Res data = result.getData();
        // 4、生成预支付订单
        OrderCreateRes order = orderDomain.createOrder(data, orderCreateCommand);
        // 若是C端用户下单则缓存并返回预支付单订单信息
        if(OrderEnum.OrderType.MEMBER == orderCreateCommand.getOrderType()){
            orderRepository.savePrePayOrder(order, memberOrderCreateCommand);
            saveCreateSettleOrder(order);
            return order;
        }else if (OrderEnum.OrderType.CHANNEL == orderCreateCommand.getOrderType()){
            orderDomain.orderAggSave(order.getOrderAgg());
            saveCreateSettleOrder(order);
            // 7、后续扣减库存、扣减采购金、外部供应链订单请求创建订单放在支付后的异步处理中
            orderService.orderBalancePay(identity, order.getOrderNo());
        }
        return order;
    }

    @Override

    public OrderCreateRes createMemberPrePayOrder(OrderCreateCommand orderCreateCommand,
                                                  MemberOrderCreateCommand memberOrderCreateCommand) {
        return doMemberPrePayOrder(orderCreateCommand, memberOrderCreateCommand);
    }

    @Override
    public OrderCreateRes getOrderCreateResByRedis(MemberOrderCreateCommand memberOrderCreateCommand) {
        return orderDomain.getPrePayOrder(
                new MemberOrderCreateCommand(memberOrderCreateCommand.getStoreId(), memberOrderCreateCommand.getAccountId()));
    }

    /**
     * 下单节点结算 hook: 创建 settle_order 容器 (无金额明细, 与支付 hook 幂等去重)
     *
     * <p>同一 (orderNo, scene=0, reverseRef=0) 由 domain 先查后写, 重复调用只更新驱动节点,
     * 不产生重复行; 与订单落库同事务, 失败一起回滚。</p>
     *
     * @param order 下单结果
     */
    private void saveCreateSettleOrder(OrderCreateRes order) {
        if (order == null || order.getOrderAgg() == null || CollUtil.isEmpty(order.getOrderAgg().getSkuOrderList())) {
            return;
        }
        SkuOrderVO firstSku = order.getOrderAgg().getSkuOrderList().get(0);
        if (firstSku.getSupplierId() == null) {
            return;
        }
        SettleOrderNodeCommand command = new SettleOrderNodeCommand();
        command.setOrderNo(order.getOrderNo());
        command.setSupplierId(firstSku.getSupplierId());
        command.setNode(SettleOrderNodeEnum.CREATE);
        command.setNodeTime(java.time.LocalDateTime.now());
        command.setSettleType(firstSku.getSettleOrderType());
        settleDomain.saveSettleOrderOnNode(command);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderCreateRes createOrderAgain(List<String> orderNoList) {
        for (String orderNo : orderNoList) {
            OrderRes orderRes = queryService.orderAggVO(orderNo);
            if (orderRes == null){
                ThrowsException.exception(BaseErrorCode.NODATA);
            }
            List<SkuOrderVO> skuOrderList = orderRes.getSkuOrderList();
            OrderCreateCommand orderCreateCommand = new OrderCreateCommand();
            orderCreateCommand.setOrderType(orderRes.getOrderType());
            orderCreateCommand.setShipVO(orderRes.getShipVO());
            orderCreateCommand.setChannelId(orderRes.getChannelId());
            List<OrderItemCommand> orderGoodsList = new ArrayList<>();
            skuOrderList.forEach(skuOrder -> {
                StoreGoodsDetailOutVO storeGoodsRpcVO = goodsApi.selectBySkuId(orderRes.getChannelId(), orderRes.getStoreId(), skuOrder.getSkuId());
                orderGoodsList.add(new OrderItemCommand(storeGoodsRpcVO.getId(), skuOrder.getSkuId(), skuOrder.getCount()));
            });
            orderCreateCommand.setOrderGoodsList(orderGoodsList);
            MemberOrderCreateCommand memberOrderCreateCommand = new MemberOrderCreateCommand();
            memberOrderCreateCommand.setStoreId(orderRes.getStoreId());
            memberOrderCreateCommand.setAccountId(SecurityUtils.getAccountId());
            memberOrderCreateCommand.setUserName(SecurityUtils.getUsername());
            memberOrderCreateCommand.setNickName(SecurityUtils.getNickName());
            return doMemberPrePayOrder(orderCreateCommand, memberOrderCreateCommand);
        }
        return null;
    }

    /**
     * 执行C端用户订单提交流程
     */
    public OrderCreateRes doMemberPrePayOrder(OrderCreateCommand orderCreateCommand, MemberOrderCreateCommand memberOrderCreateCommand) {
        List<OrderItemCommand> orderGoodsList = orderCreateCommand.getOrderGoodsList();
        if (CollUtil.isEmpty(orderGoodsList)) {
            ThrowsException.exception(BaseErrorCode.PARAM, "订单商品不能为空");
        }
        List<GoodsVO> goodsList = orderGoodsList.stream()
                .map(item -> {
                    GoodsVO goodsVO = new GoodsVO();
                    goodsVO.setStoreGoodsId(item.getStoreGoodsId());
                    goodsVO.setSkuId(item.getSkuId());
                    goodsVO.setNum(item.getCount());
                    return goodsVO;
                }).collect(Collectors.toList());

        // 可支付校验
        Long channelId = orderCreateCommand.getChannelId();
        HuiFuPurseInfo huiFuPurseInfo = accountPurseApi.queryHuiFuPurse(channelId);
        String huifuId = huiFuPurseInfo.getHuifuId();
        orderCreateCommand.setBenefitTripartiteId(huifuId);
        Long shipId = orderCreateCommand.getShipId();
        ShipVO shipVO = new ShipVO();
        if (shipId != null){
            ShipAddressRes shipAddressRes = shipAddressDomain.detail(shipId);
            TransferUtils.transfer(shipAddressRes,shipVO);
            if (Objects.isNull(shipAddressRes)){
                ThrowsException.exception(BaseErrorCode.PARAM, "收货地址不存在");
            }
            shipVO.setShipPhone(shipAddressRes.getShipPhone() == null ? StrUtil.EMPTY : shipAddressRes.getShipPhone().toString());
            orderCreateCommand.setShipVO(shipVO);
        }
        // 商品校验
        OrderGoodsCheckReq checkReq = new OrderGoodsCheckReq();
        List<String> area = StrUtil.split(shipVO.getShipArea(), ",");
        checkReq.setChannelId(orderCreateCommand.getChannelId())
                .setStoreId(memberOrderCreateCommand.getStoreId())
                .setShipProvinceCode(shipVO.getShipProvinceCode())
                .setShipProvince(CollUtil.get(area,0))
                .setShipCityCode(shipVO.getShipCityCode())
                .setShipCity(CollUtil.get(area,1))
                .setShipAreaCode(shipVO.getShipAreaCode())
                .setShipArea(CollUtil.get(area,2))
                .setShipAddress(shipVO.getShipArea())
                .setShipName(shipVO.getShipName());

        PlatformResult<OrderGoodsCheckV2Res> checkResult = goodsApi.orderCheck(checkReq, goodsList);
        if (!checkResult.isSuccess()) {
            ThrowsException.exception(BaseErrorCode.PARAM, checkResult.getMessage());
        }

        // 生成订单
        OrderGoodsCheckV2Res checkData = checkResult.getData();
        StoreGoodsDetailRpcVO storeGoodsDetailRpcVO = checkData.getGoodsInfo().get(0);
        memberOrderCreateCommand.setStoreId(storeGoodsDetailRpcVO.getStoreId());
        memberOrderCreateCommand.setAccountId(SecurityUtils.getAccountId());
        orderCreateCommand.setChannelId(storeGoodsDetailRpcVO.getChannelId());
        //  创建订单 + 保存预支付订单
        OrderCreateRes order = orderDomain.createOrder(checkData, orderCreateCommand);
        orderDomain.savePrePayOrder(order, memberOrderCreateCommand);
        saveCreateSettleOrder(order);
        return order;
    }

    @Override
    @DistributedLock("'memberRefund:' + #consumerPaymentCommand.accountId + ':' + #consumerPaymentCommand.storeId")
    public OrderRes commitMemberPrePayOrder(CommitMemberOrderCommand consumerPaymentCommand) {

        // 查缓存
        OrderCreateRes order = orderDomain.getPrePayOrder(
                new MemberOrderCreateCommand(consumerPaymentCommand.getStoreId(), consumerPaymentCommand.getAccountId()));

        if (Objects.isNull(order)) {
            throw new PlatformException(BaseErrorCode.NODATA);
        }

        // 落库
        orderDomain.orderAggSave(order.getOrderAgg());
        saveCreateSettleOrder(order);

        // 删除缓存
        orderRepository.delPrePayOrder(
                new MemberOrderCreateCommand(consumerPaymentCommand.getStoreId(), consumerPaymentCommand.getAccountId()));
        // 落库发下单消息
        localMessageApi.orderExpireClose(order.getOrderAgg().getOrderNo());
        return order.getOrderAgg();
    }

    @Override
    public PayBaseResult memberPayOrder(PayMemberOrderCommand command) {
        OrderRes orderRes = orderDomain.orderAggVO(command.getOrderNo());
        if (Objects.isNull(orderRes)) {
            throw new PlatformException(BaseErrorCode.NODATA);
        }

        // 组装支付对象
        OrderPayReq orderPayReq = buildOrderPayReq(orderRes, command.getPaymentType());
        // 调用支付API
        WxMiniPayResult payBaseResult = orderPayApi.orderPay(orderPayReq);
        orderDomain.batchUpdateOrderState(Collections.singletonList(orderRes.getOrderNo()), OrderEnum.State.NEW, OrderEnum.State.MEMBER_WAIT_PAY, null);
        OrderDTO orderUpdate = new OrderDTO();
        orderUpdate.setId(orderRes.getId());
        orderUpdate.setPayTime(LocalDateTime.now());
        orderUpdate.setPayType(command.getPaymentType());
        orderDomain.orderEdit(orderUpdate);
        localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(orderRes), OrderEnum.State.NEW, OrderEnum.State.MEMBER_WAIT_PAY,SecurityUtils.getAccountId(),SecurityUtils.getIdentity());

        return payBaseResult;
    }

    @Override
    public Boolean changeOrderShip(OrderShipCommand command) {
        MemberOrderCreateCommand cacheCommand = new MemberOrderCreateCommand(command.getStoreId(), command.getAccountId());
        ShipVO shipVO = command.getShipVO();
        if (shipVO.getId() != null){
            ShipAddressRes shipAddressRes = shipAddressDomain.detail(shipVO.getId());
            if (Objects.isNull(shipAddressRes)){
                ThrowsException.exception(BaseErrorCode.PARAM, "收货地址不存在");
            }
            BeanUtils.copyProperties(shipAddressRes, shipVO);
            shipVO.setShipPhone(shipAddressRes.getShipPhone() == null ? StrUtil.EMPTY : shipAddressRes.getShipPhone().toString());
        }
        try {
            // 1. 查询缓存中的订单
            OrderCreateRes orderCreateRes = orderDomain.getPrePayOrder(cacheCommand);

            if (Objects.nonNull(orderCreateRes) && Objects.nonNull(orderCreateRes.getOrderAgg())) {
                // 缓存逻辑：复用领域层核心校验
                OrderRes orderRes = orderCreateRes.getOrderAgg();
                Map<Long, Money> goodsFreight = orderDomain.validateOrderShipChange(orderRes, shipVO);
                orderDomain.validateFreightUnchanged(orderRes, goodsFreight);

                // 线程安全更新缓存地址
                OrderCreateRes newOrder = copyAndUpdateShipInfo(orderCreateRes,shipVO);
                orderRepository.savePrePayOrder(newOrder, cacheCommand);

                log.info("修改预支付订单地址成功(缓存), orderId={}", command.getOrderNo());
                return true;
            } else {
                // 数据库逻辑：直接调用领域层方法（完全复用，无重复代码）
                Boolean result = orderDomain.changeOrderShip(command);
                log.info("修改订单地址成功(数据库), orderId={}, 结果={}", command.getOrderNo(), result);
                return result;
            }
        } catch (Exception e) {
            log.error("修改订单地址失败, orderId={}", command.getOrderNo(), e);
            throw new PlatformException(BaseErrorCode.UPDATE, "修改订单收货地址失败：" + e.getMessage());
        }
    }

    // 订单支付请求构建方法
    private OrderPayReq buildOrderPayReq(OrderRes order, PaymentEnum.PayType payType) {
        OrderPayReq orderPayReq = new OrderPayReq();
        orderPayReq.setOrderNo(order.getOrderNo());
        orderPayReq.setConsumeType(EarningsEnum.ConsumeType.GOODS);
        orderPayReq.setOrderAmount(order.getAmount().getStoreAmount());
        orderPayReq.setPayAmount(order.getAmount().getPayAmount());
        orderPayReq.setOrderInfo(order.getRemark());
        orderPayReq.setGoodsInfo("订单号:" + order.getId());
        orderPayReq.setAccountId(SecurityUtils.getAccountId());
        orderPayReq.setAccountName(SecurityUtils.getUsername());
        orderPayReq.setPayType(payType);
        orderPayReq.setChannelId(order.getChannelId());
        // 身份落支付单: 回调侧按身份归属订单与支付成功事件
        orderPayReq.setIdentity(SecurityUtils.getIdentity());

        return orderPayReq;
    }


    public OrderGoodsCheckReq buildOrderGoodsCheckReq(OrderCreateCommand orderCreateCommand, MemberOrderCreateCommand memberOrderCreateCommand) {
        OrderGoodsCheckReq req = new OrderGoodsCheckReq();
        req.setChannelId(orderCreateCommand.getChannelId());
        req.setStoreId(memberOrderCreateCommand.getStoreId());
        ShipVO shipVO = orderCreateCommand.getShipVO();
        req.setShipAreaCode(shipVO.getShipAreaCode());
        req.setShipCityCode(shipVO.getShipCityCode());
        req.setShipProvinceCode(shipVO.getShipProvinceCode());
        req.setShipAddress(shipVO.getShipArea());
        return req;
    }

    public List<GoodsVO> buildGoodsVO(List<OrderItemCommand> orderGoodsList){
        List<GoodsVO> goodsList = new ArrayList<>();
        orderGoodsList.forEach(x->{
            GoodsVO goodsVO = new GoodsVO();
            goodsVO.setStoreGoodsId(x.getStoreGoodsId());
            goodsVO.setSkuId(x.getSkuId());
            goodsVO.setNum(x.getCount());
            goodsList.add(goodsVO);
        });
        return goodsList;
    }
    /**
     * 复制对象并更新收货地址（解决线程安全问题）
     */
    private OrderCreateRes copyAndUpdateShipInfo(OrderCreateRes original, ShipVO shipVO) {
        OrderCreateRes copy = new OrderCreateRes();

        // 拷贝原有属性
        OrderRes orderRes = TransferUtils.transfer(original.getOrderAgg(), OrderRes.class);
        orderRes.setShipVO(shipVO);
        copy.setOrderAgg(orderRes);

        return copy;
    }
}
