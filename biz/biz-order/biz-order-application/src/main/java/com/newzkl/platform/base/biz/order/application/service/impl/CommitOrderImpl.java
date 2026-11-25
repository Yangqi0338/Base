package com.newzkl.platform.base.biz.order.application.service.impl;

import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.constant.OrderErrorCode;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.order.application.service.CommitOrder;
import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.CciActivityApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PayApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.domain.service.ShipAddressDomain;
import com.newzkl.platform.base.biz.order.model.dto.MemberComboBalanceDTO;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckQuery;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckRes;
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
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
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
    private final PayApi orderPayApi;
    private final QueryService queryService;
    private final PurseApi accountPurseApi;
    private final OrderRepository orderRepository;
    private final ShipAddressDomain shipAddressDomain;
    private final LocalMessageApi localMessageApi;
    private final CciActivityApi cciActivityApi;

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
        if(OrderEnum.OrderType.MEMBER == orderCreateCommand.getOrderType()){
            orderRepository.savePrePayOrder(order, memberOrderCreateCommand);
            return order;
        }else if (OrderEnum.OrderType.CHANNEL == orderCreateCommand.getOrderType()){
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
        if (shipId != null){
            ShipAddressRes shipAddressRes = shipAddressDomain.detail(shipId);
            TransferUtils.transfer(shipAddressRes,shipVO);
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
                .setShipProvince(CollUtil.get(area,0))
                .setShipCityCode(shipVO.getShipCityCode())
                .setShipCity(CollUtil.get(area,1))
                .setShipAreaCode(shipVO.getShipAreaCode())
                .setShipArea(CollUtil.get(area,2))
                .setShipAddress(shipVO.getShipArea())
                .setShipName(shipVO.getShipName());

        PlatformResult<OrderGoodsCheckV2Res> checkResult = goodsApi.orderCheck(checkReq, goodsList);
        ThrowsException.isFalse(checkResult.isSuccess(), BaseErrorCode.PARAM, checkResult.getMessage());

        // 生成订单
        OrderGoodsCheckV2Res checkData = checkResult.getData();
        // CCI 分销活动校验(activityId 为空时零影响)
        CciActivityCheckRes cciSnapshot = checkCciActivity(orderCreateCommand, checkData);
        StoreGoodsDetailRpcVO storeGoodsDetailRpcVO = checkData.getGoodsInfo().get(0);
        memberOrderCreateCommand.setStoreId(storeGoodsDetailRpcVO.getStoreId());
        memberOrderCreateCommand.setAccountId(SecurityUtils.getAccountId());
        orderCreateCommand.setChannelId(storeGoodsDetailRpcVO.getChannelId());
        //  创建订单 + 保存预支付订单
        OrderCreateRes order = orderDomain.createOrder(checkData, orderCreateCommand);
        fillCciSnapshot(order.getOrderAgg(), cciSnapshot);
        orderDomain.savePrePayOrder(order, memberOrderCreateCommand);
        return order;
    }

    /**
     * CCI 分销活动下单校验
     *
     * <p>activityId 为空时跳过(普通下单链路零影响); 非空时校验活动当前可用且整单商品全在活动内, 返回快照供订单落库冗余</p>
     *
     * @param orderCreateCommand 建单命令(携带 activityId)
     * @param checkData 商品校验结果(SPU 集来源)
     * @return 活动快照; activityId 为空时返回 null
     */
    private CciActivityCheckRes checkCciActivity(OrderCreateCommand orderCreateCommand, OrderGoodsCheckV2Res checkData) {
        if (orderCreateCommand.getActivityId() == null) {
            return null;
        }
        List<Long> spuIdList = checkData.getGoodsInfo().stream()
                .map(StoreGoodsDetailRpcVO::getSpuId)
                .distinct()
                .collect(Collectors.toList());
        CciActivityCheckQuery query = new CciActivityCheckQuery();
        query.setActivityId(orderCreateCommand.getActivityId());
        query.setSpuIdList(spuIdList);
        CciActivityCheckRes snapshot = cciActivityApi.checkAndSnapshot(query);
        ThrowsException.isFalse(Boolean.TRUE.equals(snapshot.getUsable()), BaseErrorCode.CUSTOM, "CCI分销活动不可用或已结束");
        Set<Long> validSpuIds = new HashSet<>(snapshot.getValidSpuIds() == null ? List.of() : snapshot.getValidSpuIds());
        boolean allInActivity = validSpuIds.containsAll(spuIdList);
        ThrowsException.isFalse(allInActivity, BaseErrorCode.CUSTOM, "部分商品不在CCI分销活动内");
        return snapshot;
    }

    /**
     * 回填活动快照到订单聚合
     *
     * <p>结算节点与售后限制项自活动快照原样落库; 快照节点为空时按 PAY_FINISH 兜底(存量活动口径)</p>
     */
    private void fillCciSnapshot(OrderRes orderRes, CciActivityCheckRes snapshot) {
        if (orderRes == null || snapshot == null) {
            return;
        }
        orderRes.setActivityId(snapshot.getActivityId());
        orderRes.setActivityNo(snapshot.getActivityNo());
        CciActivityEnum.SettleNode settleNode = snapshot.getSettleNode() == null
                ? CciActivityEnum.SettleNode.PAY_FINISH : snapshot.getSettleNode();
        orderRes.setSettleNode(settleNode);
        orderRes.setRefundLimitList(snapshot.getRefundLimitList() == null ? List.of() : snapshot.getRefundLimitList());
    }

    /**
     * 提交预支付订单时二次校验活动可用性
     *
     * <p>仅校验活动本身可用(不再验商品集, 预下单阶段已验过); 普通单 activityId 为空时零影响</p>
     */
    private void recheckCciActivity(OrderRes orderRes) {
        if (orderRes == null || orderRes.getActivityId() == null) {
            return;
        }
        CciActivityCheckQuery query = new CciActivityCheckQuery();
        query.setActivityId(orderRes.getActivityId());
        CciActivityCheckRes snapshot = cciActivityApi.checkAndSnapshot(query);
        ThrowsException.isFalse(Boolean.TRUE.equals(snapshot.getUsable()), BaseErrorCode.CUSTOM, "CCI分销活动不可用或已结束, 订单无法提交");
    }

    @Override
    @DistributedLock("'memberRefund:' + #consumerPaymentCommand.accountId + ':' + #consumerPaymentCommand.storeId")
    public OrderRes commitMemberPrePayOrder(CommitMemberOrderCommand consumerPaymentCommand) {

        // 查缓存
        OrderCreateRes order = orderDomain.getPrePayOrder(
                new MemberOrderCreateCommand(consumerPaymentCommand.getStoreId(), consumerPaymentCommand.getAccountId()));

        ThrowsException.isTrue(Objects.isNull(order), OrderErrorCode.NOT_EXISTS);

        // 活动单落库前二次校验活动可用性(防预下单到提交之间窗口/状态变化)
        recheckCciActivity(order.getOrderAgg());

        // 落库
        orderDomain.orderAggCreate(order.getOrderAgg());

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
        ThrowsException.isTrue(Objects.isNull(orderRes), OrderErrorCode.NOT_EXISTS);

        // 服务端按优先级计算抵扣: 余额优先全扣, CCI 补差额, 剩余走三方; 前端只选组合方式不传金额
        Money payAmount = orderRes.getAmount().getPayAmount();
        boolean useBalance = Boolean.TRUE.equals(command.getUseBalance());
        boolean useCci = Boolean.TRUE.equals(command.getUseCci());
        Money balanceAmount = Money.ZERO;
        Money cciAmount = Money.ZERO;
        if (useBalance || useCci) {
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
        }
        Money comboAmount = balanceAmount.add(cciAmount);
        Money huifuAmount = payAmount.subtract(comboAmount);

        // 先扣款后拉汇付: 扣款失败(余额不足)整单支付失败并当场返还已扣部分, 不拉三方支付
        if (comboAmount.greaterThan(Money.ZERO)) {
            accountPurseApi.deductComboPay(orderRes.getOrderNo(), SecurityUtils.getAccountId(), cciAmount, balanceAmount);
        }

        if (huifuAmount.greaterThan(Money.ZERO)) {
            // 组装支付对象, 三方支付部分仅为差额
            OrderPayReq orderPayReq = buildOrderPayReq(orderRes, command.getPaymentType());
            orderPayReq.setPayAmount(huifuAmount);
            WxMiniPayResult payBaseResult;
            try {
                // 调用支付API
                payBaseResult = orderPayApi.orderPay(orderPayReq);
            } catch (Exception e) {
                // 拉汇付失败: 已扣的 CCI/余额当场返还, 不留无主扣款
                if (comboAmount.greaterThan(Money.ZERO)) {
                    accountPurseApi.refundComboPay(orderRes.getOrderNo());
                }
                throw e;
            }
            savePaySnapshotAndNotify(orderRes, command, cciAmount, balanceAmount);
            return payBaseResult;
        }

        // 全额抵扣: 余额+CCI 覆盖全部应付, 无三方支付部分, 对齐回调链路直接推进支付成功
        savePaySnapshotAndNotify(orderRes, command, cciAmount, balanceAmount);
        advancePaidState(orderRes);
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
        orderDomain.batchUpdateOrderState(Collections.singletonList(orderRes.getOrderNo()), OrderEnum.State.NEW, OrderEnum.State.MEMBER_WAIT_PAY, null);
        OrderDTO orderUpdate = new OrderDTO();
        orderUpdate.setId(orderRes.getId());
        orderUpdate.setPayTime(LocalDateTime.now());
        orderUpdate.setPayType(command.getPaymentType());
        if (cciAmount.greaterThan(Money.ZERO)) {
            orderUpdate.setCciPayAmount(cciAmount);
        }
        if (balanceAmount.greaterThan(Money.ZERO)) {
            orderUpdate.setBalancePayAmount(balanceAmount);
        }
        orderDomain.orderEdit(orderUpdate);
        localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(orderRes), OrderEnum.State.NEW, OrderEnum.State.MEMBER_WAIT_PAY, SecurityUtils.getAccountId(), SecurityUtils.getIdentity());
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
        int rows = orderDomain.batchUpdateOrderState(Collections.singletonList(orderRes.getOrderNo()),
                OrderEnum.State.MEMBER_WAIT_PAY, OrderEnum.State.CHANNEL_WAIT_PAY, null);
        if (rows < 1) {
            log.error("全额抵扣支付成功但订单非会员待付款, 未流转, 需人工核查返还, orderNo={}", orderRes.getOrderNo());
            return;
        }
        localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(orderRes), OrderEnum.State.MEMBER_WAIT_PAY, OrderEnum.State.CHANNEL_WAIT_PAY, AccountEnum.Identity.PLATFORM.getCode(), AccountEnum.Identity.PLATFORM);
    }

    @Override
    public Boolean changeOrderShip(OrderShipCommand command) {
        MemberOrderCreateCommand cacheCommand = new MemberOrderCreateCommand(command.getStoreId(), command.getAccountId());
        ShipVO shipVO = command.getShipVO();
        if (shipVO.getId() != null){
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
        } catch (PlatformException | BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("修改订单地址失败, orderId={}", command.getOrderNo(), e);
            throw new PlatformException(OrderErrorCode.SHIP_CHANGE_FAILED);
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
