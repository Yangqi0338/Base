package com.newzkl.platform.base.biz.order.application.rpc;

import cn.hutool.core.lang.Opt;
import com.newzkl.platform.base.biz.order.model.vo.OrderAmountVO;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.CommitOrder;
import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.application.service.OrderTagViewService;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.CciActivityApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.biz.order.facade.model.api.order.*;
import com.newzkl.platform.base.biz.order.facade.model.hdh.ItemInfo;
import com.newzkl.platform.base.biz.order.facade.model.hdh.OrderCallbackRequest;
import com.newzkl.platform.base.biz.order.facade.model.hdh.PkgInfo;
import com.newzkl.platform.base.biz.order.facade.model.order.*;
import com.newzkl.platform.base.biz.order.model.dto.MemberDealStatDTO;
import com.newzkl.platform.base.biz.order.model.dto.OrderStateRecordEntity;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrder;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciOrderActivityDTO;
import com.newzkl.platform.base.biz.order.model.req.*;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleOrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.res.OrderCreateRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderVO;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.domain.utils.COrderStateMachine;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;
import com.newzkl.platform.base.common.ddd.model.vo.SpuTagsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单 Facade 实现
 *
 * @author KC
 * @date
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderFacadeImpl implements OrderFacade {

    private final OrderService orderService;
    private final OrderDomain orderDomain;
    private final LocalMessageApi localMessageApi;
    private final QueryService queryService;
    private final CommitOrder commitOrder;
    private final GoodsApi goodsApi;
    private final OrderRepository orderRepository;
    private final RefundRepository refundRepository;
    private final SettleRepository settleRepository;
    private final CciActivityApi cciActivityApi;
    @Autowired
    private OrderTagViewService tagViewService;

    @Override
    public ApiOrderRes apiSubmitOrder(ApiOrderSubmitRpcReq rpcReq) {
        Long accountId = rpcReq.getChannelId();
        ApiOrderSubmitReq orderReq = rpcReq.getReq();
        OrderCreateCommand orderCreateCommand = new OrderCreateCommand();
        orderCreateCommand.setChannelId(accountId);
        orderCreateCommand.setOrderType(OrderEnum.OrderType.CHANNEL);
        // openapi 入口订单来源固定为乐态，主体为渠道商
        orderCreateCommand.setPlatformType(ThirdPartyOrderEnum.PlatformTypeEnum.LE_TAI);
        orderCreateCommand.setShipVO(TransferUtils.transfer(orderReq, ShipVO.class));
        orderCreateCommand.setOrderGoodsList(TransferUtils.transfers(orderReq.getOrderGoodsList(), apiOrderSubmitItemReq -> {
            OrderItemCommand orderItemCommand = new OrderItemCommand();
            orderItemCommand.setSkuId(apiOrderSubmitItemReq.getSkuId());
            orderItemCommand.setCount(apiOrderSubmitItemReq.getCount());
            return orderItemCommand;
        }));
        orderCreateCommand.setRemark(orderReq.getRemark());
        orderCreateCommand.setOutOrderNo(orderReq.getOutOrderNo());
        OrderCreateRes orderCreateRes = commitOrder.commitOrder(orderCreateCommand, new MemberOrderCreateCommand());
        return TransferUtils.transfer(orderCreateRes, orderCreateRes1 -> {
            ApiOrderRes apiOrderRes = new ApiOrderRes();
            apiOrderRes.setPayState(CommonEnum.YesOrNo.YES);
            apiOrderRes.setOrderNo(orderCreateRes1.getOrderNo());
            OrderAmountVO orderAmountVO = Opt.of(orderCreateRes1.getOrderAgg()).map(OrderRes::getAmount).orElse(new OrderAmountVO());
            apiOrderRes.setSupplierAmount(orderAmountVO.getSupplierAmount());
            apiOrderRes.setChannelPayAmount(orderAmountVO.getChannelPayAmount());
            return apiOrderRes;
        });
    }

    @Override
    public Page<ApiOrderVO> apiList(ApiOrderListRpcQuery rpcQuery) {
        ApiOrderReq apiOrderReq = rpcQuery.getReq();
        //参数转换
        OrderQuery orderQuery = TransferUtils.transfer(apiOrderReq, OrderQuery.class);
        ThrowsException.isTrue(rpcQuery.getChannelId() == null, BaseErrorCode.PARAM, "缺少调用账号");
        orderQuery.setChannelId(rpcQuery.getChannelId());
        //分页查询
        Page<OrderVO> apiOrderPageVOPage = queryService.orderVOList(orderQuery);
        AccountEnum.Identity identity = AccountEnum.Identity.getByCode(rpcQuery.getViewerIdentityCode());
        return TransferUtils.transferPage(apiOrderPageVOPage, order -> {
            OrderRes visible = tagViewService.view(TransferUtils.transfer(order, OrderRes.class), identity);
            ApiOrderVO response = TransferUtils.transfer(order, ApiOrderVO.class);
            response.setSpuTags(spuTags(visible));
            return response;
        });
    }

    @Override
    public ApiOrderAggVO apiDetail(ApiOrderDetailRpcQuery rpcQuery) {
        String outOrderNo = rpcQuery.getOutOrderNo();
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOutOrderNo(outOrderNo);
        ThrowsException.isTrue(rpcQuery.getChannelId() == null, BaseErrorCode.PARAM, "缺少调用账号");
        orderQuery.setChannelId(rpcQuery.getChannelId());
        OrderRes orderRes = orderDomain.orderAggVO(orderQuery);
        orderRes = tagViewService.view(orderRes, AccountEnum.Identity.getByCode(rpcQuery.getViewerIdentityCode()));
        ApiOrderAggVO apiOrderAggVO = new ApiOrderAggVO();
        apiOrderAggVO.setOrder(TransferUtils.transfer(orderRes, ApiOrderVO.class));
        apiOrderAggVO.getOrder().setSpuTags(spuTags(orderRes));
        apiOrderAggVO.setOrderItem(TransferUtils.transfers(orderRes.getSkuOrderList(), sku -> {
            ApiSkuOrderVO response = TransferUtils.transfer(sku, ApiSkuOrderVO.class);
            response.setTags(sku.getSpuInfo() == null ? List.of() : sku.getSpuInfo().getTags());
            return response;
        }));
        return apiOrderAggVO;
    }

    private static List<SpuTagsVO> spuTags(OrderRes order) {
        if (order.getSpuInfoList() == null) {
            return List.of();
        }
        return order.getSpuInfoList().stream().map(info -> {
                    Long spuId = info == null ? null : info.numericId();
                    return spuId == null ? null : new SpuTagsVO(spuId, info.getTags());
                })
                .filter(Objects::nonNull)
                .distinct().toList();
    }

    @Override
    public void apiConfirm(ApiOrderConfirmRpcReq rpcReq) {
        ApiOrderConfirmReq confirmReq = rpcReq.getReq();
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOutOrderNo(confirmReq.getOutOrderNo());
        orderQuery.resetQuerySingle();
        OrderVO order =  CollUtil.getFirst(queryService.orderVOList(orderQuery).getRecords());
        ThrowsException.isTrue(order == null, BaseErrorCode.PARAM, "外部订单号错误");
        //查询SKU订单ID
        SkuOrderQuery skuOrderQuery = new SkuOrderQuery();
        skuOrderQuery.setOrderNo(order.getOrderNo());
        skuOrderQuery.setSkuIdList(confirmReq.getSkuIdList());
        List<SkuOrderVO> skuOrderVOList = queryService.skuOrderVOList(skuOrderQuery).getRecords();
        List<String> skuOrderNoList = skuOrderVOList.stream().map(SkuOrderVO::getSkuOrderNo).collect(Collectors.toList());
        if(ObjectUtil.isNotEmpty(skuOrderNoList)){
            orderService.receiveSkuOrder(order.getOrderNo(), skuOrderNoList);
        }
    }

    @Override
    public Long apiFreight(ApiOrderFreightRpcQuery rpcQuery) {
        Long accountId = rpcQuery.getChannelId();
        ApiOrderFreightReq orderReq = rpcQuery.getReq();
        ShipVO shipVO = new ShipVO();
        shipVO.setShipName(orderReq.getShipName());
        shipVO.setShipPhone(orderReq.getShipPhone());
        shipVO.setShipArea(orderReq.getShipArea());
        shipVO.setShipAddress(orderReq.getShipAddress());
        shipVO.setShipProvinceCode(orderReq.getShipProvinceCode());
        shipVO.setShipCityCode(orderReq.getShipCityCode());
        shipVO.setShipAreaCode(orderReq.getShipAreaCode());
        shipVO.setShipZipCode(orderReq.getShipZipCode());
        List<OrderItemCommand> orderItemCommandList = TransferUtils.transfers(orderReq.getOrderGoodsList(), new Function<ApiOrderSubmitItemReq, OrderItemCommand>() {
            @Override
            public OrderItemCommand apply(ApiOrderSubmitItemReq apiOrderItemReq) {
                OrderItemCommand orderItemCommand = new OrderItemCommand();
                orderItemCommand.setSkuId(apiOrderItemReq.getSkuId());
                orderItemCommand.setCount(apiOrderItemReq.getCount());
                return orderItemCommand;
            }
        });
        OrderCreateCommand orderCreateCommand = new OrderCreateCommand();
        orderCreateCommand.setChannelId(accountId);
        orderCreateCommand.setShipVO(shipVO);
        orderCreateCommand.setOrderGoodsList(orderItemCommandList);
        return orderService.channelRealOrderFreight(orderCreateCommand);
    }

    @Override
    public List<OrderStateVO> apiOrderState(ApiOrderStateRpcQuery rpcQuery) {
        Long accountId = rpcQuery.getChannelId();
        List<String> outOrderNoList = rpcQuery.getOutOrderNoList();
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOutOrderNoList(outOrderNoList);
        List<String> orderNoList = queryService.orderNoList(orderQuery);
        ThrowsException.isTrue(ObjectUtil.isEmpty(orderNoList), BaseErrorCode.PARAM, "外部订单号错误");
        return queryService.accountOrderState(accountId, orderNoList);
    }

    @Override
    public OrderRelationVO orderRelation(OrderRelationRpcQuery rpcQuery) {
        return queryService.orderRelation(rpcQuery.getOrderNo(), rpcQuery.getSpuId());
    }

    @Override
    public boolean orderMemberPay(OrderMemberPayRpcReq rpcReq) {
        List<String> orderNoList = rpcReq.getOrderNoList();
        if (CollUtil.isEmpty(orderNoList)) {
            return false;
        }
        boolean allAdvanced = true;
        for (String orderNo : orderNoList) {
            // 逐单 CAS: 已关闭/已取消的订单命中 0 行, 不写状态记录, 由调用方阻断支付成功事件
            int rows = orderDomain.batchUpdateOrderState(Collections.singletonList(orderNo),
                    OrderEnum.State.MEMBER_WAIT_PAY, OrderEnum.State.CHANNEL_WAIT_PAY, null);
            if (rows < 1) {
                log.error("会员支付成功但订单非C端待付款, 未流转, 需人工核查退款, orderNo={}", orderNo);
                allAdvanced = false;
                continue;
            }
            OrderRes orderRes = orderDomain.orderAggVO(orderNo);
            localMessageApi.sendOrderNewRecordEvent(Collections.singletonList(orderRes), OrderEnum.State.MEMBER_WAIT_PAY, OrderEnum.State.CHANNEL_WAIT_PAY, AccountEnum.Identity.PLATFORM.getCode(), AccountEnum.Identity.PLATFORM);
        }
        return allAdvanced;
    }

    @Override
    public void save(OrderStateRecordRPC orderStateRecordRPC) {
        // 将RPC传输模型转换为领域实体
        OrderStateRecordEntity entity = new OrderStateRecordEntity();
        BeanUtils.copyProperties(orderStateRecordRPC, entity);

        // 调用领域服务完成保存
        orderDomain.createStateRecord(entity);
    }

    /**
     * 会订货订单状态回调处理
     *
     * <p>单次回调在事务内完成: 200 按包裹发货, 300 按回调 SKU 收货, 500/700 关闭订单,
     * 任一环节失败抛出异常由控制器转 success=0 并回滚, 不得静默成功</p>
     *
     * @param callbackRequest 回调请求参数 (含外部订单号 + 三方状态码 + 包裹列表)
     * @return 处理成功或同状态幂等返回 {@code true}, 否则 {@code false}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean handleStatusCallback(OrderCallbackRequest callbackRequest) {
        // 1. 解析外部订单号
        String userOrderNum = callbackRequest.getUserOrderNum();
        if (StrUtil.isBlank(userOrderNum)) {
            log.warn("回调外部订单号为空");
            return false;
        }

        // 2. 查询订单（确保存在）—— 经 domain 聚合读, 不直连 repository
        OrderRes orderRes = orderDomain.orderAggVO(userOrderNum);
        if (orderRes == null) {
            log.warn("未查询到订单，外部订单号：{}", userOrderNum);
            return false;
        }
        log.info("查询到订单，ID：{}，当前状态：{}", orderRes.getId(), orderRes.getOrderState());

        // 3. 三方状态码映射为我方状态码
        Integer thirdPartyCode = callbackRequest.getOrderStatusCode();
        OrderEnum.State ourCode = ThirdPartyOrderEnum.ThirdPartyStateMapping.getOurCodeByThirdPartyCode(thirdPartyCode);
        if (ourCode == null) {
            log.warn("三方状态码映射失败，三方码：{}，订单ID：{}", thirdPartyCode, orderRes.getId());
            return false;
        }

        OrderEnum.State currentState = orderRes.getOrderState();
        if (currentState == null) {
            log.warn("状态解析失败，当前状态码：{}，目标状态码：{}，订单ID：{}", null, ourCode, orderRes.getId());
            return false;
        }
        if (currentState == ourCode) {
            log.info("订单状态未变更，无需处理，订单ID：{}，状态：{}", orderRes.getId(), currentState.getValue());
            return true;
        }

        if (ourCode == OrderEnum.State.CLOSE) {
            boolean closed = orderService.thirdPartyCloseOrder(orderRes.getOrderNo());
            if (closed) {
                log.info("订单关闭成功，订单ID：{}，{}→{}", orderRes.getId(), currentState.getValue(), ourCode.getValue());
            } else {
                log.warn("订单关闭失败，订单ID：{}，当前状态：{}", orderRes.getId(), currentState.getValue());
            }
            return closed;
        }

        // 1/100 仅做同状态幂等确认, 不跨过付款/派发节点强制推进
        if (ourCode == OrderEnum.State.MEMBER_WAIT_PAY || ourCode == OrderEnum.State.WAIT_DELIVER) {
            log.warn("订单状态与回调不一致，仅支持同状态幂等，订单ID：{}，当前状态：{}，回调状态：{}",
                    orderRes.getId(), currentState.getValue(), ourCode.getValue());
            return false;
        }

        try {
            COrderStateMachine.transition(currentState, ourCode);
        } catch (IllegalArgumentException e) {
            log.error("状态转换非法，订单ID：{}，当前状态：{}，目标状态：{}，原因：{}",
                    orderRes.getId(), currentState.getValue(), ourCode.getValue(), e.getMessage());
            return false;
        }

        if (ourCode == OrderEnum.State.WAIT_RECEIVE) {
            boolean delivered = handleWaitReceive(orderRes, callbackRequest);
            if (delivered) {
                log.info("订单发货成功，订单ID：{}，{}→{}", orderRes.getId(), currentState.getValue(), ourCode.getValue());
            }
            return delivered;
        }
        if (ourCode == OrderEnum.State.DOWN_RECEIVE) {
            boolean received = handleDownReceive(orderRes, callbackRequest);
            if (received) {
                log.info("订单收货成功，订单ID：{}，{}→{}", orderRes.getId(), currentState.getValue(), ourCode.getValue());
            }
            return received;
        }
        return false;
    }

    @Override
    public Map<Long, String> getOrderNo(OrderIdRpcQuery rpcQuery) {
        List<Long> orderId = rpcQuery.getOrderIdList();
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setIdList(orderId);
        orderQuery.resetQueryList();
        Map<Long, String> collect = orderDomain.orderPage(orderQuery).getRecords().stream().collect(CommonUtil.toMap(OrderVO::getId, OrderVO::getOrderNo));
        return new HashMap<>(collect);
    }

    @Override
    public Map<String, Long> getOrderId(OrderNoRpcQuery rpcQuery) {
        List<String> orderNo = rpcQuery.getOrderNoList();
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOrderNoList(orderNo);
        orderQuery.resetQueryList();
        Map<String, Long> collect = orderDomain.orderPage(orderQuery).getRecords().stream().collect(CommonUtil.toMap(OrderVO::getOrderNo, OrderVO::getId));
        return new HashMap<>(collect);
    }

    @Override
    public Map<Long, Long> getOrderChannelId(OrderIdRpcQuery rpcQuery) {
        List<Long> orderId = rpcQuery.getOrderIdList();
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setIdList(orderId);
        orderQuery.resetQueryList();
        Map<Long, Long> collect = orderDomain.orderPage(orderQuery).getRecords().stream()
                .collect(CommonUtil.toMap(OrderVO::getId, OrderVO::getChannelId));
        return new HashMap<>(collect);
    }

    @Override
    public OrderAggRpcRes orderAggVO(OrderIdRpcQuery rpcQuery) {
        if (rpcQuery == null || CollUtil.isEmpty(rpcQuery.getOrderIdList())) {
            return null;
        }
        // 整单聚合只支持单个订单; 多 ID 显式拒绝, 避免静默丢弃
        ThrowsException.isTrue(rpcQuery.getOrderIdList().size() > 1, BaseErrorCode.PARAM,
                "订单聚合查询只支持单个订单主键");
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOrderIdList(rpcQuery.getOrderIdList());
        OrderRes orderRes = orderDomain.orderAggVO(orderQuery);
        if (orderRes == null) {
            return null;
        }
        OrderAggRpcRes result = new OrderAggRpcRes();
        result.setOrderId(orderRes.getId());
        result.setStoreId(orderRes.getStoreId());
        result.setSkuOrderList(TransferUtils.transfers(orderRes.getSkuOrderList(), SkuOrderMessageVO.class));
        return result;
    }

    @Override
    public OrderCommissionRpcRes orderCommissionBase(OrderIdRpcQuery rpcQuery) {
        if (rpcQuery == null || CollUtil.isEmpty(rpcQuery.getOrderIdList())) {
            return null;
        }
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setIdList(rpcQuery.getOrderIdList());
        orderQuery.resetQueryList();
        OrderRes orderRes = orderDomain.orderAggVO(orderQuery);
        if (orderRes == null) {
            return null;
        }
        OrderCommissionRpcRes result = new OrderCommissionRpcRes();
        result.setOrderId(orderRes.getId());
        result.setOrderNo(orderRes.getOrderNo());
        // 会员订单报单人 = 购买账号, 分佣追代起点 (generation 0)
        result.setReporterAccountId(orderRes.getMemberId());
        result.setPayAmount(orderRes.getAmount() == null ? null : orderRes.getAmount().getPayAmount());
        // 支付口径金额透传, 支付事件绑定快照落活动关联表
        result.setBalancePayAmount(orderRes.getBalancePayAmount());
        result.setCciPayAmount(orderRes.getCciPayAmount());
        // 订单类别读订单 ext_column1 (泛化扩展列, 分佣侧活动订单判定用)
        result.setExtColumn1(orderRes.getExtColumn1());
        // 活动ID读订单 ext_column2 (泛化扩展列, 订单表活动标记唯一真源)
        result.setActivityId(orderRes.getExtColumn2());
        // 商品金额与 SPU 编号透传, 月度账单营收/商品数快照口径
        result.setGoodsAmount(orderRes.getAmount() == null ? null : orderRes.getAmount().getGoodsAmount());
        result.setSpuId(orderRes.getSpuId());
        // 结算节点读源活动订单关联表 (原订单快照列迁出); 普通单/插件缺席为 null
        List<CciOrderActivityDTO> relations = cciActivityApi.listOrderActivity(List.of(orderRes.getId()));
        result.setSettleNode(relations.isEmpty() ? null : relations.get(0).getSettleNode());
        return result;
    }

    @Override
    public List<Long> orderIdsBySettleRecord(SettleRecordOrderRpcQuery rpcQuery) {
        if (rpcQuery == null || rpcQuery.getSettleRecordId() == null) {
            return List.of();
        }
        SettleOrderQuery query = new SettleOrderQuery();
        query.setSettleRecordId(rpcQuery.getSettleRecordId());
        return settleRepository.settleOrderList(query).stream()
                .map(SettleOrder::getOrderId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    @Override
    public Map<OrderEnum.State, Long> countOrderByState(OrderStateCountRpcQuery rpcQuery) {
        Long accountId = rpcQuery.getChannelId();
        Collection<OrderEnum.State> orderStates = rpcQuery.getOrderStates();
        Map<OrderEnum.State, Long> result = new LinkedHashMap<>();
        if (accountId == null || CollUtil.isEmpty(orderStates)) {
            return result;
        }
        for (OrderEnum.State state : orderStates) {
            OrderQuery orderQuery = new OrderQuery();
            orderQuery.setChannelId(accountId);
            orderQuery.setOrderState(state);
            Integer count = orderRepository.orderCount(orderQuery);
            result.put(state, count == null ? 0L : count.longValue());
        }
        return result;
    }

    @Override
    public List<MemberDealStatRpcVO> memberDealStats(MemberDealStatRpcQuery rpcQuery) {
        if (rpcQuery == null || CollUtil.isEmpty(rpcQuery.getMemberIdList())) {
            return List.of();
        }
        List<MemberDealStatDTO> statList = orderRepository.memberDealStats(rpcQuery.getMemberIdList());
        if (CollUtil.isEmpty(statList)) {
            return List.of();
        }
        return TransferUtils.transfers(statList, MemberDealStatRpcVO.class);
    }

    @Override
    public Map<RefundEnum.State, Long> countRefundByState(RefundStateCountRpcQuery rpcQuery) {
        Long accountId = rpcQuery.getChannelId();
        Collection<RefundEnum.State> refundStates = rpcQuery.getRefundStates();
        Map<RefundEnum.State, Long> result = new LinkedHashMap<>();
        if (accountId == null || CollUtil.isEmpty(refundStates)) {
            return result;
        }
        for (RefundEnum.State state : refundStates) {
            RefundQuery refundQuery = new RefundQuery();
            refundQuery.setChannelId(accountId);
            refundQuery.setRefundStateList(Collections.singletonList(state));
            result.put(state, refundRepository.refundPage(refundQuery).getTotal());
        }
        return result;
    }

    /**
     * 按会员账号查已购 (支付过) 的铺货行
     *
     * <p>「是否买过」角标用, 支付过即算退款不回退; 参数空短路返回空集</p>
     *
     * @param rpcQuery 会员账号ID + 铺货 SPU 行 ID 集
     * @return 已购铺货行 ID 集 (入参子集, 去重), 无已购返回空集
     */
    @Override
    public Set<Long> purchasedStoreGoodsIds(PurchasedStoreGoodsRpcQuery rpcQuery) {
        if (rpcQuery == null || rpcQuery.getAccountId() == null || CollUtil.isEmpty(rpcQuery.getStoreGoodsIdList())) {
            return Set.of();
        }
        return orderRepository.purchasedStoreGoodsIds(rpcQuery.getAccountId(), rpcQuery.getStoreGoodsIdList());
    }

    /**
     * 待收货回调发货
     *
     * <p>先完成全部包裹的商品映射与归属校验, 再逐包裹复用正常发货服务;
     * 任一包裹缺物流/商品或 SKU 未映射时不发货</p>
     *
     * @param order           交易单
     * @param callbackRequest 回调请求
     * @return true=已提交发货, false=无可发货数据
     */
    private boolean handleWaitReceive(OrderRes order, OrderCallbackRequest callbackRequest) {
        List<PkgInfo> packages = packagesWithStatus(callbackRequest.getPkgList(), 200);
        if (CollUtil.isEmpty(packages)) {
            log.warn("待收货回调无待收货包裹，订单ID：{}", order.getId());
            return false;
        }
        Map<String, Integer> outSkuCounts = collectOutSkuCounts(packages);
        if (outSkuCounts == null) {
            log.warn("待收货回调商品数据不完整，订单ID：{}", order.getId());
            return false;
        }
        Map<String, ApiSkuVO> skuByOutId = querySkuByOutIds(outSkuCounts.keySet());
        Set<Long> innerSkuIds = innerSkuIds(skuByOutId, outSkuCounts.keySet(), order.getId());
        if (innerSkuIds == null) {
            return false;
        }
        List<SkuOrderVO> orderSkuList = queryOrderSkuList(order.getOrderNo(), innerSkuIds);
        Set<Long> orderSkuIds = orderSkuList.stream().map(SkuOrderVO::getSkuId).collect(Collectors.toSet());
        if (!orderSkuIds.containsAll(innerSkuIds)) {
            log.warn("回调商品不属于该订单，订单ID：{}，内部SKU：{}", order.getId(), innerSkuIds);
            return false;
        }

        List<DeliverCommand> commands = new ArrayList<>();
        for (PkgInfo pkgInfo : packages) {
            if (StrUtil.isBlank(pkgInfo.getExpressCompany()) || StrUtil.isBlank(pkgInfo.getExpressNum())) {
                log.warn("待收货包裹缺少物流信息，订单ID：{}，包裹号：{}", order.getId(), pkgInfo.getPkgNo());
                return false;
            }
            Map<String, Integer> packageCounts = collectItemCounts(pkgInfo.getItemList());
            if (packageCounts == null || packageCounts.isEmpty()) {
                log.warn("待收货包裹缺少商品信息，订单ID：{}，包裹号：{}", order.getId(), pkgInfo.getPkgNo());
                return false;
            }
            List<DeliverItemCommand> deliverItems = packageCounts.entrySet().stream()
                    .map(entry -> {
                        DeliverItemCommand item = new DeliverItemCommand();
                        item.setSkuId(skuByOutId.get(entry.getKey()).getId());
                        item.setCount(entry.getValue());
                        return item;
                    })
                    .collect(Collectors.toList());
            DeliverCommand command = new DeliverCommand();
            command.setOrderNo(order.getOrderNo());
            command.setExpressCompanyName(pkgInfo.getExpressCompany());
            command.setExpressNo(pkgInfo.getExpressNum());
            command.setExpressMobile("");
            command.setDeliverItemCommandList(deliverItems);
            commands.add(command);
        }
        commands.forEach(orderService::deliverCreate);
        return true;
    }

    /**
     * 已收货回调收货
     *
     * <p>只回收回调覆盖且仍待收货的 SKU 订单, 已收货/已关闭 SKU 跳过;
     * 无待收货 SKU 时按幂等成功处理</p>
     *
     * @param order           交易单
     * @param callbackRequest 回调请求
     * @return true=已收货或幂等, false=数据不合法
     */
    private boolean handleDownReceive(OrderRes order, OrderCallbackRequest callbackRequest) {
        List<PkgInfo> packages = packagesWithStatus(callbackRequest.getPkgList(), 300);
        if (CollUtil.isEmpty(packages)) {
            log.warn("已收货回调无已收货包裹，订单ID：{}", order.getId());
            return false;
        }
        Map<String, Integer> outSkuCounts = collectOutSkuCounts(packages);
        if (outSkuCounts == null) {
            log.warn("已收货回调商品数据不完整，订单ID：{}", order.getId());
            return false;
        }
        Map<String, ApiSkuVO> skuByOutId = querySkuByOutIds(outSkuCounts.keySet());
        Set<Long> innerSkuIds = innerSkuIds(skuByOutId, outSkuCounts.keySet(), order.getId());
        if (innerSkuIds == null) {
            return false;
        }
        List<SkuOrderVO> orderSkuList = queryOrderSkuList(order.getOrderNo(), innerSkuIds);
        Set<Long> orderSkuIds = orderSkuList.stream().map(SkuOrderVO::getSkuId).collect(Collectors.toSet());
        if (!orderSkuIds.containsAll(innerSkuIds)) {
            log.warn("回调商品不属于该订单，订单ID：{}，内部SKU：{}", order.getId(), innerSkuIds);
            return false;
        }
        List<String> waitReceiveSkuOrderNos = orderSkuList.stream()
                .filter(skuOrder -> skuOrder.getOrderState() == OrderEnum.State.WAIT_RECEIVE)
                .map(SkuOrderVO::getSkuOrderNo)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(waitReceiveSkuOrderNos)) {
            log.info("回调SKU均非待收货，按幂等处理，订单ID：{}", order.getId());
            return true;
        }
        orderService.receiveSkuOrder(order.getOrderNo(), waitReceiveSkuOrderNos);
        return true;
    }

    /**
     * 筛选指定子订单状态的包裹
     *
     * @param pkgList    包裹列表
     * @param statusCode 子订单状态码
     * @return 匹配的包裹
     */
    private List<PkgInfo> packagesWithStatus(List<PkgInfo> pkgList, int statusCode) {
        if (CollUtil.isEmpty(pkgList)) {
            return Collections.emptyList();
        }
        Integer target = statusCode;
        return pkgList.stream()
                .filter(pkgInfo -> pkgInfo != null && target.equals(pkgInfo.getOrderStatusCode()))
                .collect(Collectors.toList());
    }

    /**
     * 汇总全部包裹的外部 SKU 数量
     *
     * @param packages 包裹列表
     * @return 外部 SKU → 数量, 商品数据不合法返回 null
     */
    private Map<String, Integer> collectOutSkuCounts(List<PkgInfo> packages) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (PkgInfo pkgInfo : packages) {
            Map<String, Integer> packageCounts = collectItemCounts(pkgInfo.getItemList());
            if (packageCounts == null) {
                return null;
            }
            packageCounts.forEach((outSkuId, count) -> counts.merge(outSkuId, count, Integer::sum));
        }
        return counts;
    }

    /**
     * 汇总单个包裹的商品数量
     *
     * @param itemList 商品列表
     * @return 外部 SKU → 数量, 商品数据不合法返回 null
     */
    private Map<String, Integer> collectItemCounts(List<ItemInfo> itemList) {
        if (CollUtil.isEmpty(itemList)) {
            return null;
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (ItemInfo item : itemList) {
            if (item == null || StrUtil.isBlank(item.getSkuId())
                    || item.getNumber() == null || item.getNumber() <= 0) {
                return null;
            }
            counts.merge(item.getSkuId(), item.getNumber(), Integer::sum);
        }
        return counts;
    }

    /**
     * 按外部 SKU 批量查询内部 SKU
     *
     * @param outSkuIds 外部 SKU 集合
     * @return 外部 SKU → 内部 SKU
     */
    private Map<String, ApiSkuVO> querySkuByOutIds(Collection<String> outSkuIds) {
        List<ApiSkuVO> skuList = goodsApi.querySkuIdListByOutId(new ArrayList<>(outSkuIds));
        if (CollUtil.isEmpty(skuList)) {
            return Collections.emptyMap();
        }
        return skuList.stream()
                .filter(sku -> sku != null && StrUtil.isNotBlank(sku.getOutSkuId()))
                .collect(Collectors.toMap(ApiSkuVO::getOutSkuId, Function.identity(),
                        (existing, replacement) -> existing));
    }

    /**
     * 取全部外部 SKU 对应的内部 SKU 主键
     *
     * @param skuByOutId 外部 SKU → 内部 SKU
     * @param outSkuIds  外部 SKU 集合
     * @param orderId    订单ID, 仅用于日志
     * @return 内部 SKU 主键集合, 任一外部 SKU 未映射返回 null
     */
    private Set<Long> innerSkuIds(Map<String, ApiSkuVO> skuByOutId, Collection<String> outSkuIds, Long orderId) {
        Set<Long> innerSkuIds = new LinkedHashSet<>();
        for (String outSkuId : outSkuIds) {
            ApiSkuVO sku = skuByOutId.get(outSkuId);
            if (sku == null || sku.getId() == null) {
                log.warn("存在未映射的外部SKU，订单ID：{}，外部SKU：{}", orderId, outSkuId);
                return null;
            }
            innerSkuIds.add(sku.getId());
        }
        return innerSkuIds;
    }

    /**
     * 查询订单下指定内部 SKU 的 SKU 订单
     *
     * @param orderNo 交易单号
     * @param skuIds  内部 SKU 集合
     * @return SKU 订单列表
     */
    private List<SkuOrderVO> queryOrderSkuList(String orderNo, Collection<Long> skuIds) {
        SkuOrderQuery skuOrderQuery = new SkuOrderQuery();
        skuOrderQuery.setOrderNo(orderNo);
        skuOrderQuery.setSkuIdList(new ArrayList<>(skuIds));
        Page<SkuOrderVO> page = queryService.skuOrderVOList(skuOrderQuery);
        if (page == null || CollUtil.isEmpty(page.getRecords())) {
            return Collections.emptyList();
        }
        return page.getRecords();
    }
}
