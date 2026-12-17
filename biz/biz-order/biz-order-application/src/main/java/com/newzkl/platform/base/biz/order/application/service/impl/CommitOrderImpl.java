package com.newzkl.platform.base.biz.order.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.order.application.service.CommitOrder;
import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.ext.OrderBizExt;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.domain.service.ShipAddressDomain;
import com.newzkl.platform.base.biz.order.model.dto.MemberComboBalanceDTO;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.req.*;
import com.newzkl.platform.base.biz.order.model.res.OrderCreateRes;
import com.newzkl.platform.base.biz.order.model.res.ShipAddressRes;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.*;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.OrderErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 订单提交接口实现
 *
 * @author KC
 * @date
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommitOrderImpl implements CommitOrder {
    private final OrderDomain orderDomain;
    private final OrderService orderService;
    private final GoodsApi goodsApi;
    private final QueryService queryService;
    private final PurseApi accountPurseApi;
    private final OrderRepository orderRepository;
    private final ShipAddressDomain shipAddressDomain;
    private final LocalMessageApi localMessageApi;
    /** 订单业务扩展点 (多插件按序执行, 缺席空集) */
    @Autowired(required = false)
    private List<OrderBizExt> orderCreateExtList = List.of();

    @Override
    public OrderCreateRes commitOrder(OrderCreateCommand orderCreateCommand,
                                      MemberOrderCreateCommand memberOrderCreateCommand) {
        // 1、获取用户信息 包含渠道商id、运营商id
        // 2、获取商品信息、校验商品状态、库存并返回运费
        List<OrderItemCommand> orderGoodsList = orderCreateCommand.getOrderGoodsList();
        List<GoodsVO> goodsList = buildGoodsVO(orderGoodsList);
        PlatformResult<OrderGoodsCheckV2Res> result = goodsApi.orderCheck(buildOrderGoodsCheckReq(orderCreateCommand, memberOrderCreateCommand), goodsList);
        ThrowsException.isFalse(result.isSuccess(), result.getCode(), result.getMessage());
        // 3、根据货源拆分订单数据，若是外部供应链商品则异步请求运费
        OrderGoodsCheckV2Res data = result.getData();
        // 4、生成预支付订单
        OrderCreateRes order = orderDomain.createOrder(data, orderCreateCommand);
        // 若是C端用户下单则缓存并返回预支付单订单信息
        if (OrderEnum.OrderType.MEMBER == orderCreateCommand.getOrderType()) {
            orderRepository.savePrePayOrder(order, memberOrderCreateCommand);
            return order;
        } else if (OrderEnum.OrderType.CHANNEL == orderCreateCommand.getOrderType()) {
            orderDomain.orderAggCreate(order.getOrderAgg());
            // 7、后续扣减库存、扣减采购金、外部供应链订单请求创建订单放在支付后的异步处理中
            orderService.orderBalancePay(order.getOrderNo());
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderCreateRes createOrderAgain(List<String> orderNoList) {
        for (String orderNo : orderNoList) {
            OrderRes orderRes = queryService.orderAggVO(orderNo);
            ThrowsException.isTrue(orderRes == null, OrderErrorCode.NOT_EXISTS);
            List<SkuOrderVO> skuOrderList = orderRes.getSkuOrderList();
            OrderCreateCommand orderCreateCommand = new OrderCreateCommand();
            orderCreateCommand.setOrderType(orderRes.getOrderType());
            orderCreateCommand.setShipVO(orderRes.getShipVO());
            orderCreateCommand.setChannelId(orderRes.getChannelId());
            // CCI 活动单重新下单沿用原单活动, 否则重建命令丢 activityId, 提交后按普通单落库, 分佣不发放
            orderCreateCommand.setActivityId(orderRes.getExtColumn2());
            // 业务来源沿用原单
            orderCreateCommand.setBizType(orderRes.getBizType());
            orderCreateCommand.setBizParam(orderRes.getBizParam());
            List<OrderItemCommand> orderGoodsList = new ArrayList<>();
            skuOrderList.forEach(skuOrder -> {
                Long storeGoodsId = goodsApi.selectBySkuId(orderRes.getChannelId(), orderRes.getStoreId(), skuOrder.getSkuId());
                orderGoodsList.add(new OrderItemCommand(storeGoodsId, skuOrder.getSkuId(), skuOrder.getCount()));
            });
            orderCreateCommand.setOrderGoodsList(orderGoodsList);
            MemberOrderCreateCommand memberOrderCreateCommand = new MemberOrderCreateCommand();
            memberOrderCreateCommand.setStoreId(orderRes.getStoreId());
            memberOrderCreateCommand.setAccountId(SecurityUtils.getAccountId());
            memberOrderCreateCommand.setUserName(SecurityUtils.getUsername());
            memberOrderCreateCommand.setNickName(SecurityUtils.getInfo().getNickname());
            return doMemberPrePayOrder(orderCreateCommand, memberOrderCreateCommand);
        }
        return null;
    }

    /**
     * 执行C端用户订单提交流程
     */
    public OrderCreateRes doMemberPrePayOrder(OrderCreateCommand orderCreateCommand, MemberOrderCreateCommand memberOrderCreateCommand) {
        List<OrderItemCommand> orderGoodsList = orderCreateCommand.getOrderGoodsList();
        ThrowsException.isTrue(CollUtil.isEmpty(orderGoodsList), BaseErrorCode.PARAM, "订单商品不能为空");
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
        if (shipId != null) {
            ShipAddressRes shipAddressRes = shipAddressDomain.detail(shipId);
            TransferUtils.transfer(shipAddressRes, shipVO);
            ThrowsException.isTrue(Objects.isNull(shipAddressRes), BaseErrorCode.PARAM, "收货地址不存在");
            shipVO.setShipPhone(shipAddressRes.getShipPhone() == null ? StrUtil.EMPTY : shipAddressRes.getShipPhone().toString());
            orderCreateCommand.setShipVO(shipVO);
        }
        // 商品校验
        OrderGoodsCheckReq checkReq = new OrderGoodsCheckReq();
        List<String> area = StrUtil.split(shipVO.getShipArea(), ",");
        checkReq.setChannelId(orderCreateCommand.getChannelId())
                .setStoreId(memberOrderCreateCommand.getStoreId())
                .setShipProvinceCode(shipVO.getShipProvinceCode())
                .setShipProvince(CollUtil.get(area, 0))
                .setShipCityCode(shipVO.getShipCityCode())
                .setShipCity(CollUtil.get(area, 1))
                .setShipAreaCode(shipVO.getShipAreaCode())
                .setShipArea(CollUtil.get(area, 2))
                .setShipAddress(shipVO.getShipArea())
                .setShipName(shipVO.getShipName());

        PlatformResult<OrderGoodsCheckV2Res> checkResult = goodsApi.orderCheck(checkReq, goodsList);
        ThrowsException.isFalse(checkResult.isSuccess(), BaseErrorCode.PARAM, checkResult.getMessage());

        // 生成订单
        OrderGoodsCheckV2Res checkData = checkResult.getData();
        // 订单业务扩展点创建前置校验 (多插件实现按序执行, 缺席零影响; 校验抛业务异常整单拦截)
        if (CollUtil.isNotEmpty(orderCreateExtList)) {
            orderCreateExtList.forEach(ext -> ext.preCreateCheck(orderCreateCommand));
        }
        StoreGoodsDetailRpcVO storeGoodsDetailRpcVO = checkData.getGoodsInfo().get(0);
        memberOrderCreateCommand.setStoreId(storeGoodsDetailRpcVO.getStoreId());
        memberOrderCreateCommand.setAccountId(SecurityUtils.getAccountId());
        orderCreateCommand.setChannelId(storeGoodsDetailRpcVO.getChannelId());
        //  创建订单 + 保存预支付订单
        OrderCreateRes order = orderDomain.createOrder(checkData, orderCreateCommand);
        //活动ID原样回显到顶层, 随预下单缓存保存供查询接口返回
        order.setActivityId(orderCreateCommand.getActivityId());
        //业务来源原样回显, 随预下单缓存保存
        order.setBizType(orderCreateCommand.getBizType());
        order.setBizParam(orderCreateCommand.getBizParam());
        orderDomain.savePrePayOrder(order, memberOrderCreateCommand);
        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @DistributedLock("'memberRefund:' + #consumerPaymentCommand.accountId + ':' + #consumerPaymentCommand.storeId")
    public OrderRes commitMemberPrePayOrder(CommitMemberOrderCommand consumerPaymentCommand) {
        // 查缓存
        OrderCreateRes order = orderDomain.getPrePayOrder(
                new MemberOrderCreateCommand(consumerPaymentCommand.getStoreId(), consumerPaymentCommand.getAccountId()));

        ThrowsException.isTrue(Objects.isNull(order), OrderErrorCode.NOT_EXISTS);
        // 落库
        orderDomain.orderAggCreate(order.getOrderAgg());
        // 删除缓存
        orderRepository.delPrePayOrder(
                new MemberOrderCreateCommand(consumerPaymentCommand.getStoreId(), consumerPaymentCommand.getAccountId()));
        localMessageApi.publishOrderCreated(order.getOrderAgg(), LocalDateTime.now());
        // 落库发下单消息
        localMessageApi.orderExpireClose(order.getOrderAgg().getOrderNo());
        return order.getOrderAgg();
    }

    /**
     * 会员订单组合支付
     *
     * @param command 支付命令 (含组合方式勾选)
     * @return 余额支付结果
     */
    @Override
    public PayBaseResult memberPayOrder(PayMemberOrderCommand command) {
        OrderRes orderRes = orderDomain.orderAggVO(command.getOrderNo());
        ThrowsException.isTrue(Objects.isNull(orderRes), OrderErrorCode.NOT_EXISTS);

        // 服务端按优先级计算抵扣: 余额优先全扣, CCI 补差额; 前端只选组合方式不传金额
        Money payAmount = orderRes.getAmount().getPayAmount();
        boolean useBalance = Boolean.TRUE.equals(command.getUseBalance());
        boolean useCci = Boolean.TRUE.equals(command.getUseCci());
        ThrowsException.isTrue(!useBalance && !useCci, OrderErrorCode.PAY_WAY_REQUIRED);
        Money balanceAmount = Money.ZERO;
        Money cciAmount = Money.ZERO;
        MemberComboBalanceDTO comboBalance = accountPurseApi.queryComboBalance(SecurityUtils.getAccountId());
        if (useBalance) {
            Money balance = Money.isNull(comboBalance.getBalance()) ? Money.ZERO : comboBalance.getBalance();
            balanceAmount = balance.greaterThan(payAmount) ? payAmount : balance;
        }
        if (useCci) {
            Money cci = Money.isNull(comboBalance.getCci()) ? Money.ZERO : comboBalance.getCci();
            Money remain = payAmount.subtract(balanceAmount);
            cciAmount = cci.greaterThan(remain) ? remain : cci;
        }
        Money comboAmount = balanceAmount.add(cciAmount);
        Money insufficientAmount = payAmount.subtract(comboAmount);

        // 余额+CCI 不足以覆盖应付: 整单失败报余额不足, 不扣款不推进支付 (不支持三方补差)
        ThrowsException.isTrue(insufficientAmount.greaterThan(Money.ZERO), OrderErrorCode.AMOUNT_LESS);

        // 先扣款后推进: 扣款失败(并发等)整单支付失败并当场返还已扣部分
        if (comboAmount.greaterThan(Money.ZERO)) {
            accountPurseApi.deductComboPay(orderRes.getOrderNo(), SecurityUtils.getAccountId(), cciAmount, balanceAmount);
        }

        // 全额抵扣: 余额+CCI 覆盖全部应付, 对齐回调链路直接推进支付成功
        savePaySnapshotAndNotify(orderRes, command, cciAmount, balanceAmount);
        advancePaidState(orderRes);
        // 发送订单支付成功MQ
        localMessageApi.memberDirectPayWithChannel(orderRes, payAmount);
        return new BalancePayResult();
    }

    /**
     * 落支付发起快照并发起支付事件
     *
     * <p>订单推进 NEW→会员待付款, 实扣金额 (CCI/余额) 随支付发起落订单供售后/分佣按实付口径取数,
     * 发下单记录事件触发下游</p>
     *
     * @param orderRes      订单
     * @param command       支付命令 (取支付类型)
     * @param cciAmount     CCI 实扣金额 (0 不落)
     * @param balanceAmount 余额实扣金额 (0 不落)
     */
    private void savePaySnapshotAndNotify(OrderRes orderRes, PayMemberOrderCommand command, Money cciAmount, Money balanceAmount) {
        transferOrderState(orderRes, OrderEnum.State.NEW, OrderEnum.State.MEMBER_WAIT_PAY);
        OrderDTO orderUpdate = new OrderDTO();
        orderUpdate.setId(orderRes.getId());
        orderUpdate.setPayTime(LocalDateTime.now());
        orderUpdate.setPayType(command.getPaymentType());
        if (balanceAmount.greaterThan(Money.ZERO)) {
            orderUpdate.setBalancePayAmount(balanceAmount);
        }
        if (cciAmount.greaterThan(Money.ZERO)) {
            orderUpdate.setCciPayAmount(cciAmount);
        }
        orderDomain.orderEdit(orderUpdate);
        sendOrderRecordEvent(orderRes, OrderEnum.State.NEW, OrderEnum.State.MEMBER_WAIT_PAY, SecurityUtils.getAccountId(), SecurityUtils.getIdentity());
    }

    /**
     * 全额抵扣支付成功推进
     *
     * <p>余额+CCI 覆盖全部应付时无三方回调, 扣款成功即支付完成:
     * 订单推进会员待付款→渠道商待付款并发支付成功事件, 与三方回调 orderMemberPay 等价
     * (分佣/下游 MQ 由该事件正常触发); 流转命中 0 行 (并发关单等) 打 ERROR 留人工核查返还</p>
     *
     * @param orderRes 订单
     */
    private void advancePaidState(OrderRes orderRes) {
        int rows = transferOrderState(orderRes, OrderEnum.State.MEMBER_WAIT_PAY, OrderEnum.State.CHANNEL_WAIT_PAY);
        if (rows < 1) {
            log.error("全额抵扣支付成功但订单非会员待付款, 未流转, 需人工核查返还, orderNo={}", orderRes.getOrderNo());
            return;
        }
        sendOrderRecordEvent(orderRes, OrderEnum.State.MEMBER_WAIT_PAY, OrderEnum.State.CHANNEL_WAIT_PAY, AccountEnum.Identity.PLATFORM.getCode(), AccountEnum.Identity.PLATFORM);
    }

    /**
     * 订单状态流转 (单订单)
     *
     * @param orderRes 订单
     * @param from     期望当前态
     * @param to       目标态
     * @return 命中行数
     */
    private int transferOrderState(OrderRes orderRes, OrderEnum.State from, OrderEnum.State to) {
        return orderDomain.batchUpdateOrderState(Collections.singletonList(orderRes.getOrderNo()), from, to, null);
    }

    /**
     * 发订单记录事件 (状态流转流水)
     *
     * @param orderRes 订单
     * @param from     流转前状态
     * @param to       流转后状态
     * @param operator 操作人ID
     * @param identity 操作身份
     */
    private void sendOrderRecordEvent(OrderRes orderRes, OrderEnum.State from, OrderEnum.State to,
                                      Long operator, AccountEnum.Identity identity) {
        localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(orderRes), from, to, operator, identity);
    }

    @Override
    public Boolean changeOrderShip(OrderShipCommand command) {
        MemberOrderCreateCommand cacheCommand = new MemberOrderCreateCommand(command.getStoreId(), command.getAccountId());
        ShipVO shipVO = command.getShipVO();
        if (shipVO.getId() != null) {
            ShipAddressRes shipAddressRes = shipAddressDomain.detail(shipVO.getId());
            ThrowsException.isTrue(Objects.isNull(shipAddressRes), BaseErrorCode.PARAM, "收货地址不存在");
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
                OrderCreateRes newOrder = copyAndUpdateShipInfo(orderCreateRes, shipVO);
                orderRepository.savePrePayOrder(newOrder, cacheCommand);

                log.info("修改预支付订单地址成功(缓存), orderId={}", command.getOrderNo());
                return true;
            } else {
                // 数据库逻辑：直接调用领域层方法（完全复用，无重复代码）
                Boolean result = orderDomain.changeOrderShip(command);
                log.info("修改订单地址成功(数据库), orderId={}, 结果={}", command.getOrderNo(), result);
                return result;
            }
        } catch (PlatformException | BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("修改订单地址失败, orderId={}", command.getOrderNo(), e);
            throw new PlatformException(OrderErrorCode.SHIP_CHANGE_FAILED);
        }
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

    public List<GoodsVO> buildGoodsVO(List<OrderItemCommand> orderGoodsList) {
        List<GoodsVO> goodsList = new ArrayList<>();
        orderGoodsList.forEach(x -> {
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
        //拷贝顶层属性(orderId/orderNo/orderState/remainTime/activityId 等, 只拷 orderAgg 会整块丢失)
        OrderCreateRes copy = TransferUtils.transfer(original, OrderCreateRes.class);

        // 拷贝原有属性并更新收货地址
        OrderRes orderRes = TransferUtils.transfer(original.getOrderAgg(), OrderRes.class);
        orderRes.setShipVO(shipVO);
        copy.setOrderAgg(orderRes);

        return copy;
    }
}
