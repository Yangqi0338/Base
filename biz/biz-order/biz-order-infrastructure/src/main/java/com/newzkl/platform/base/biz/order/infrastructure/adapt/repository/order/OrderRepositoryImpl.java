package com.newzkl.platform.base.biz.order.infrastructure.adapt.repository.order;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.statemachine.OrderStateMachine;
import com.newzkl.platform.base.biz.order.domain.statemachine.SkuOrderStateMachine;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderRelationVO;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderStateVO;
import com.newzkl.platform.base.biz.order.infrastructure.assembler.OrderAssembler;
import com.newzkl.platform.base.biz.order.infrastructure.dao.order.DeliverDAO;
import com.newzkl.platform.base.biz.order.infrastructure.dao.order.OrderDAO;
import com.newzkl.platform.base.biz.order.infrastructure.dao.order.OrderStateRecordDAO;
import com.newzkl.platform.base.biz.order.infrastructure.dao.order.SkuOrderDAO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.DeliverDO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.OrderDO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.OrderStateRecordDO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.SkuOrderDO;
import com.newzkl.platform.base.biz.order.model.dto.*;
import com.newzkl.platform.base.biz.order.model.req.MemberOrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.SkuOrderCommand;
import com.newzkl.platform.base.biz.order.model.req.query.DeliverQuery;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.OrderStateRecordQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.res.AlreadyDeliverRes;
import com.newzkl.platform.base.biz.order.model.res.OrderCreateRes;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.constant.OrderErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.executor.BatchResult;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * @author KC
 * 
 * @date
 */
@Repository
@Slf4j
@RequiredArgsConstructor
public class OrderRepositoryImpl extends RepositorySupport implements OrderRepository {

    private static final Long TIME_OUT = 60L * 60;

    /**
     * 已支付未关闭订单状态集 (「是否买过」判定用)
     *
     * <p>支付过即算, 退款不回退标识; 待付款与已关闭 (未支付) 不算</p>
     */
    private static final Set<OrderEnum.State> VALID_PAID_STATES = Set.of(
            OrderEnum.State.SENDING, OrderEnum.State.WAIT_DELIVER, OrderEnum.State.WAIT_RECEIVE,
            OrderEnum.State.DOWN_RECEIVE, OrderEnum.State.SUCCESS);

    private final OrderDAO orderDAO;
    private final SkuOrderDAO skuOrderDAO;
    private final DeliverDAO deliverDAO;
    private final OrderStateRecordDAO orderStateRecordDAO;
    private final OrderAssembler orderAssembler;

    /**
     * SkuOrderDTO 转 DO
     *
     * <p>模型收敛: amount 值对象拆平回 DO 金额列, skuInfo/spuInfo 快照直落 JSON 列;
     * 部分更新场景(如只改 settleSendState)快照与金额为 null, 不落列保留旧值</p>
     */
    private static SkuOrderDO toDO(SkuOrderDTO skuOrderDTO) {
        if (skuOrderDTO == null) {
            return null;
        }
        SkuOrderDO skuOrderDO = TransferUtils.transfer(skuOrderDTO, SkuOrderDO.class, null,
                new CopyOptions().setIgnoreError(true));
        // amount 归类值对象 ↔ DO 金额列: 字段完全对应, BeanCopy 拆平(ignoreNullValue, 部分更新不落 null 列)
        if (skuOrderDTO.getAmount() != null) {
            TransferUtils.transfer(skuOrderDTO.getAmount(), skuOrderDO);
        }
        return skuOrderDO;
    }

    /**
     * SkuOrderDO 转 DTO
     *
     * <p>模型收敛: DO 平铺金额列收成 amount 值对象, JSON 快照列回挂 skuInfo/spuInfo</p>
     */
    private static SkuOrderDTO toDTO(SkuOrderDO skuOrderDO) {
        if (skuOrderDO == null) {
            return null;
        }
        SkuOrderDTO skuOrderDTO = TransferUtils.transfer(skuOrderDO, SkuOrderDTO.class, null,
                new CopyOptions().setIgnoreError(true));
        skuOrderDTO.setAmount(TransferUtils.transfer(skuOrderDO, OrderAmountVO.class));
        skuOrderDTO.setSpuInfo(spuInfoOf(skuOrderDO));
        return skuOrderDTO;
    }

    /**
     * SPU 快照取值: JSON 列优先, 旧行无快照则以 DO 独立列(spuId/spuName/spuChannelType)兜底
     */
    private static OrderSpuInfo spuInfoOf(SkuOrderDO skuOrderDO) {
        if (skuOrderDO.getSpuInfo() != null) {
            return skuOrderDO.getSpuInfo();
        }
        if (skuOrderDO.getSpuChannelType() == null && skuOrderDO.getSpuName() == null) {
            return null;
        }
        OrderSpuInfo fallback = new OrderSpuInfo();
        fallback.setId(skuOrderDO.getSpuId() == null ? null : String.valueOf(skuOrderDO.getSpuId()));
        fallback.setName(skuOrderDO.getSpuName());
        fallback.setChannelType(skuOrderDO.getSpuChannelType());
        return fallback;
    }

    /**
     * OrderDTO 转 DO: amount 值对象 BeanCopy 拆平 + SPU 快照列 + platformType 取快照首项
     */
    private static OrderDO toDO(OrderDTO orderDTO) {
        OrderDO orderDO = TransferUtils.transfer(orderDTO, OrderDO.class);
        TransferUtils.transfer(orderDTO.getAmount(), orderDO);

        // order 级 platformType 列: 取值快照首项(兼容当前无购物车单 spu 业务)
        OrderSpuInfo firstSpuInfo = CollUtil.getFirst(orderDTO.getSpuInfoList());
        if (firstSpuInfo != null) {
            orderDO.setSupplierId(firstSpuInfo.getSupplierId());
            orderDO.setPlatformType(firstSpuInfo.getPlatformType());
        }
        return orderDO;
    }

    /**
     * OrderDO 转 DTO: 平铺金额列收成 amount + 逗号串状态日志解析为 List
     */
    private static OrderDTO orderToDTO(OrderDO orderDO) {
        OrderDTO orderDTO = TransferUtils.transfer(orderDO, OrderDTO.class);
        if (orderDTO != null) {
            orderDTO.setAmount(TransferUtils.transfer(orderDO, OrderAmountVO.class));
        }
        return orderDTO;
    }

    @Override
    public OrderDTO order(OrderQuery query) {
        OrderDO orderDO = getOne(orderDAO, orderDAO.getLw(query));
        return orderToDTO(orderDO);
    }

    @Override
    public Page<OrderDTO> orderList(OrderQuery orderQuery) {
        Page<OrderDO> page = orderDAO.selectPage(RepositorySupport.page(orderQuery), orderDAO.getLw(orderQuery).orderByDesc(OrderDO::getId));
        return TransferUtils.transferPage(page, OrderRepositoryImpl::orderToDTO);
    }

    @Override
    public Map<OrderEnum.State, Integer> stateCountMap(OrderQuery orderQuery) {
        orderQuery.addGroupField(OrderDO::getOrderState);
        List<Map<String, Object>> countMap = orderDAO.countMapWithOrderByQuery(orderDAO.getLw(orderQuery).unwrapAlias(), orderQuery);
        Map<OrderEnum.State, Integer> resultMap = new HashMap<>();
        countMap.forEach(map -> {
            // fieldSQL 顺序: group 字段在前(order_state AS count0), count(*) 追加在后(AS count1)
            Integer state = BizCountMap.getIntCount(map, 0);
            Integer count = BizCountMap.getIntCount(map, 1);
            resultMap.put(OrderEnum.State.getByCode(state), count);
        });
        return resultMap;
    }

    @Override
    public List<MemberDealStatDTO> memberDealStats(List<Long> memberIdList) {
        if (CollUtil.isEmpty(memberIdList)) {
            return List.of();
        }
        return orderDAO.memberDealStats(memberIdList, OrderEnum.OrderType.MEMBER.getCode());
    }

    @Override
    public Page<SkuOrderDTO> skuOrderList(SkuOrderQuery orderQuery) {
        Page<SkuOrderDO> page = skuOrderDAO.selectPage(RepositorySupport.page(orderQuery), skuOrderDAO.getLw(orderQuery));
        return TransferUtils.transferPage(page, OrderRepositoryImpl::toDTO);
    }

    @Override
    public List<SkuOrderDTO> skuOrderListByOrderNos(List<String> orderNoList) {
        if (CollUtil.isEmpty(orderNoList)) {
            return Collections.emptyList();
        }
        SkuOrderQuery skuOrderQuery = new SkuOrderQuery();
        skuOrderQuery.setOrderNoList(orderNoList);
        return skuOrderDAO.selectList(skuOrderDAO.getLw(skuOrderQuery)).stream()
                .map(OrderRepositoryImpl::toDTO).collect(Collectors.toList());
    }

    @Override
    public int updateSkuRefundingCount(String orderNo, Long skuId, Integer count) {
        return skuOrderDAO.updateSkuRefundingCount(orderNo, skuId, count);
    }

    @Override
    public int updateOrderRefund(String orderNo, CommonEnum.YesOrNo refund) {
        OrderQuery query = new OrderQuery();
        query.setOrderNoList(List.of(orderNo));
        return orderDAO.update(orderDAO.getLw(query).toUpdate()
                .set(OrderDO::getRefund, refund)
        );
    }

    @Override
    public List<SkuRefundDTO> skuRefundResList(String orderNo, List<Long> skuIds) {
        SkuOrderQuery query = new SkuOrderQuery();
        query.setOrderNo(orderNo);
        query.setSkuIdList(skuIds);
        // 单表固定列简单查询, 走 getLw + MP select 取代 XML (supplier_id 列 DO 未映射且 DTO 无读取方, 不再查)
        return skuOrderDAO.selectList(skuOrderDAO.getLw(query)
                        .select(SkuOrderDO::getSkuId, SkuOrderDO::getSpuId, SkuOrderDO::getSkuOrderNo,
                                SkuOrderDO::getOrderState, SkuOrderDO::getCount, SkuOrderDO::getRefundingCount,
                                SkuOrderDO::getRefundedCount, SkuOrderDO::getDeliverCount))
                .stream()
                .map(d -> {
                    SkuRefundDTO dto = TransferUtils.transfer(d, SkuRefundDTO.class);
                    // DO.count -> DTO.orderCount, DO.orderState -> DTO.skuOrderState 字段名不同, 手动映射
                    dto.setOrderCount(d.getCount());
                    dto.setSkuOrderState(d.getOrderState());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    @Override
    public int batchUpdateOrderState(List<String> orderNoList, OrderEnum.State sourceState, OrderEnum.State toState, OrderExt orderExt) {
        // 状态机守卫: 非法流转直接拒绝, 避免脏状态落库
        OrderStateMachine.assertTransit(sourceState, toState);
        OrderDO orderDO = new OrderDO();
        if (toState == OrderEnum.State.CLOSE) {
            orderDO.setCloseTime(LocalDateTime.now());
        }
        // 履约时间随主单状态回填, 出参免去回查状态记录
        if (toState == OrderEnum.State.WAIT_RECEIVE) {
            orderDO.setDeliveredTime(LocalDateTime.now());
        }
        if (toState == OrderEnum.State.DOWN_RECEIVE) {
            orderDO.setReceiveTime(LocalDateTime.now());
        }
        orderDO.setOrderExt(orderExt);
        OrderQuery query = new OrderQuery();
        query.setOrderNoList(orderNoList);
        query.setOrderState(sourceState);
        return orderDAO.update(orderDAO.getLw(query).toUpdate()
                .notEmptySet(OrderDO::getCloseTime, orderDO.getCloseTime())
                .notEmptySet(OrderDO::getDeliveredTime, orderDO.getDeliveredTime())
                .notEmptySet(OrderDO::getReceiveTime, orderDO.getReceiveTime())
                .notEmptySet(OrderDO::getOrderExt, orderDO.getOrderExt())
                .append(OrderDO::getOrderStateLog, toState)
                .set(OrderDO::getOrderState, toState)
        );
    }

    @Override
    public int batchUpdateSkuOrderState(List<String> skuOrderNoList, OrderEnum.State from, OrderEnum.State to, SkuOrderCommand skuOrderCommand) {
        // 状态机守卫: 非法流转直接拒绝
        SkuOrderStateMachine.assertTransit(from, to);
        SkuOrderQuery query = new SkuOrderQuery();
        query.setSkuOrderNoList(skuOrderNoList);
        query.setOrderState(from);
        return skuOrderDAO.update(skuOrderDAO.getLw(query).toUpdate()
                .notEmptySet(SkuOrderDO::getDeliveredTime, skuOrderCommand.getDeliveredTime())
                .notEmptySet(SkuOrderDO::getReceiveTime, skuOrderCommand.getReceiveTime())
                .append(SkuOrderDO::getOrderStateLog, to)
                .set(SkuOrderDO::getOrderState, to)
        );
    }

    @Override
    public int batchUpdateSkuOrderState(List<String> orderNoList, OrderEnum.State sourceState, OrderEnum.State toState) {
        // 状态机守卫: 非法流转直接拒绝
        SkuOrderStateMachine.assertTransit(sourceState, toState);
        SkuOrderQuery query = new SkuOrderQuery();
        query.setOrderNoList(orderNoList);
        query.setOrderState(sourceState);
        return skuOrderDAO.update(skuOrderDAO.getLw(query).toUpdate()
                .append(SkuOrderDO::getOrderStateLog, toState)
                .set(SkuOrderDO::getOrderState, toState)
        );
    }


    @Override
    public List<OrderStateVO> accountOrderState(Long accountId, List<String> orderNoList) {
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setChannelId(accountId);
        orderQuery.setOrderNoList(orderNoList);
        return list(orderDAO, orderDAO.getLw(orderQuery), OrderStateVO.class);
    }

    @Override
    public OrderRelationVO orderRelation(String orderNo, Long spuId) {
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOrderNo(orderNo);
        orderQuery.setSpuId(spuId);
        return getOne(orderDAO, orderDAO.getLw(orderQuery), OrderRelationVO.class);
    }

    @Override
    public int skuOrderEditForRefundPass(String skuOrderNo, Integer count) {
        if (StrUtil.isBlank(skuOrderNo) || count == null || count <= 0) {
            return 0;
        }
        // 条件 SQL 内部按"是否全退"决定是否置 CLOSE, 源状态不可知, 仅校验目标态合法
        SkuOrderStateMachine.assertTarget(OrderEnum.State.CLOSE);
        return skuOrderDAO.skuOrderEditForRefundPass(skuOrderNo, count, OrderEnum.State.CLOSE);
    }

    @Override
    public int skuOrderEditForRefundClose(String skuOrderNo, Integer count) {
        if (StrUtil.isBlank(skuOrderNo) || count == null || count <= 0) {
            return 0;
        }
        return skuOrderDAO.skuOrderEditForRefundClose(skuOrderNo, count);
    }

    @Override
    public int skuOrderSave(SkuOrderDTO skuOrderDTO, SkuOrderQuery skuOrderQuery) {
        // 整行写入拿不到源状态, 仅校验目标态合法性
        if (skuOrderDTO != null && skuOrderDTO.getOrderState() != null) {
            SkuOrderStateMachine.assertTarget(skuOrderDTO.getOrderState());
        }
        SkuOrderDO skuOrderDO = orderAssembler.toDO(skuOrderDTO);
        if (skuOrderQuery != null) {
            return skuOrderDAO.update(skuOrderDO, skuOrderDAO.getLw(skuOrderQuery));
        } else {
            return skuOrderDAO.insert(skuOrderDO);
        }
    }

    @Override
    public int skuOrderSave(List<SkuOrderDTO> skuList) {
        // 整行写入拿不到源状态, 仅校验目标态合法性
        skuList.stream()
                .map(SkuOrderDTO::getOrderState)
                .filter(Objects::nonNull)
                .forEach(SkuOrderStateMachine::assertTarget);
        List<SkuOrderDO> skuOrderList = skuList.stream().map(OrderRepositoryImpl::toDO).collect(Collectors.toList());
        List<BatchResult> result = skuOrderDAO.insertOrUpdate(skuOrderList);
        return 1;
    }

    @Override
    public List<AlreadyDeliverRes> getAlreadyDeliverResList(String orderNo, List<Long> skuIds) {
        SkuOrderQuery skuOrderQuery = new SkuOrderQuery();
        skuOrderQuery.setOrderNo(orderNo);
        skuOrderQuery.setSkuIdList(skuIds);
        return list(skuOrderDAO, skuOrderDAO.getLw(skuOrderQuery), AlreadyDeliverRes.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deliverSave(Deliver deliver) {
        DeliverDO model = TransferUtils.transfer(deliver, DeliverDO.class);
        return deliverDAO.insertOrUpdate(model);
    }

    @Override
    public int updateSkuDeliverCount(String orderNo, DeliverItemVO deliverItem) {
        return skuOrderDAO.updateSkuDeliverCount(orderNo, deliverItem.getSkuId(), deliverItem.getCount());
    }

    @Override
    public List<String> querySkuOrderNoList(String orderNo, List<Long> skuIdList) {
        SkuOrderQuery skuOrderQuery = new SkuOrderQuery();
        skuOrderQuery.setOrderNo(orderNo);
        skuOrderQuery.setSkuIdList(skuIdList);
        return listOneField(skuOrderDAO, skuOrderDAO.getLw(skuOrderQuery), SkuOrderDO::getSkuOrderNo);
    }

    @Override
    public boolean orderSave(OrderDTO orderEdit) {
        // 整行写入拿不到源状态, 仅校验目标态合法性
        if (orderEdit != null && orderEdit.getOrderState() != null) {
            OrderStateMachine.assertTarget(orderEdit.getOrderState());
        }
        OrderDO orderDO = toDO(orderEdit);
        return orderDAO.insertOrUpdate(orderDO);
    }

    @Override
    public void deliverDelete(Long id) {
        deliverDAO.deleteById(id);
    }

    @Override
    public Integer orderCount(OrderQuery orderQuery) {
        return Math.toIntExact(orderDAO.selectCount(orderDAO.getLw(orderQuery)));
    }

    @Override
    public int memberDeleteOrder(String orderNo, Long memberId, OrderEnum.State requiredState) {
        OrderDO update = new OrderDO();
        update.setShowDelFlag(CommonEnum.YesOrNo.NO);
        OrderQuery query = new OrderQuery();
        query.setOrderNo(orderNo);
        query.setMemberId(memberId);
        return orderDAO.update(update, orderDAO.getLw(query)
                .eq(OrderDO::getOrderState, requiredState));
    }

    @Override
    public void updateOrderShip(String orderNo, ShipVO shipVo) {
        // shipVO 为 @JsonSerializable JSON 列, 须走实体更新触发 autofill 序列化;
        // wrapper.set 不经过 MetaObjectHandler, POJO 会被驱动按二进制序列化导致 JSON 列写入报错
        OrderDO orderDO = new OrderDO();
        orderDO.setShipVO(shipVo);
        OrderQuery keyQuery = new OrderQuery();
        keyQuery.setOrderNoList(List.of(orderNo));
        orderDAO.update(orderDO, orderDAO.getLw(keyQuery));
    }

    @Override
    public List<OrderDTO> listDOByOrderStateAndUpdateTimeLessThan(OrderEnum.State orderState, LocalDateTime updateTime) {
        // 截止时间条件必须生效, 否则超时任务会关闭该状态下全部订单; 按 update_time 筛选
        // update_time 近似「进入渠道待付」时刻(会员发起支付时刷新, 与回调相差分钟级), 后续编辑刷新只会推迟关单;
        // 精确口径待新增「进入待支付时间」列
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOrderState(orderState);
        List<OrderDO> orderDOS = orderDAO.selectList(orderDAO.getLw(orderQuery)
                .lt(OrderDO::getUpdateTime, updateTime)
                .orderByDesc(OrderDO::getUpdateTime));
        return TransferUtils.transfers(orderDOS, OrderRepositoryImpl::orderToDTO);
    }

    @Override
    public List<DeliverVO> deliverListByQuery(DeliverQuery deliverQuery) {
        List<DeliverDO> list = deliverDAO.selectList(deliverDAO.getLw(deliverQuery));
        return TransferUtils.transfers(list, DeliverVO.class);
    }

    @Override
    public List<DeliverVO> deliverListByOrderNo(String orderNo) {
        DeliverQuery deliverQuery = new DeliverQuery();
        deliverQuery.setOrderNo(orderNo);
        return deliverListByQuery(deliverQuery);
    }

    @Override
    public DeliverVO deliver(Long id) {
        DeliverDO deliverDO = deliverDAO.selectById(id);
        return deliverDO == null ? null : TransferUtils.transfer(deliverDO, DeliverVO.class);
    }

    @Override
    public List<String> deliverOrderNoListByExpressPrefix(String prefix) {
        if (StrUtil.isBlank(prefix)) {
            return new ArrayList<>();
        }
        List<DeliverDO> deliverList = deliverDAO.selectList(new BaseLambdaQueryWrapper<DeliverDO>()
                .select(DeliverDO::getOrderNo)
                .likeRight(DeliverDO::getExpressNo, prefix.trim()));
        return deliverList.stream()
                .map(DeliverDO::getOrderNo)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
    }

    @Override
    public void savePrePayOrder(OrderCreateRes order, MemberOrderCreateCommand memberOrderCreateCommand) {
        RedisUtil.set(getPrePayOrderKey(memberOrderCreateCommand), order, TIME_OUT, TimeUnit.SECONDS);
    }

    @Override
    public OrderCreateRes getPrePayOrder(MemberOrderCreateCommand memberOrderCreateCommand) {
        String cacheKey = getPrePayOrderKey(memberOrderCreateCommand);
        try {
            return RedisUtil.get(cacheKey);
        } catch (ClassCastException e) {
            // 1. 记录详细日志，便于定位问题
            log.error("读取预支付订单缓存类型错误，key={}，错误信息：{}", cacheKey, e.getMessage(), e);
            // 2. 删除错误的缓存数据（避免重复报错）
            RedisUtil.del(cacheKey);
            // 3. 抛业务异常，上层统一处理
            throw new PlatformException(OrderErrorCode.NOT_EXISTS.getCode(), "预支付订单缓存数据异常，请重新生成订单");
        }
    }

    @Override
    public void delPrePayOrder(MemberOrderCreateCommand memberOrderCreateCommand) {
        RedisUtil.del(getPrePayOrderKey(memberOrderCreateCommand));
    }

    @Override
    public Long getPrePayOrderExpire(MemberOrderCreateCommand memberOrderCreateCommand) {
        String prePayOrderKey = getPrePayOrderKey(memberOrderCreateCommand);
        return RedisUtil.getRemainingTime(prePayOrderKey, TimeUnit.SECONDS);
    }

    private String getPrePayOrderKey(MemberOrderCreateCommand memberOrderCreateCommand) {
        String key = RedisEnum.Key.PRE_PAY_ORDER.getCode(memberOrderCreateCommand.getStoreId(), memberOrderCreateCommand.getAccountId());
        log.info("预订单的key:{}", key);
        return key;
    }

    @Override
    public OrderStateRecordEntity createStateRecord(OrderStateRecordEntity record) {
        OrderStateRecordDO orderStateRecordDO = TransferUtils.transfer(record, OrderStateRecordDO.class);
        if (record.getId() == null) {
            orderStateRecordDAO.insert(orderStateRecordDO);
            record.setId(orderStateRecordDO.getId());
        } else {
            orderStateRecordDAO.updateById(orderStateRecordDO);
        }
        return record;
    }

    @Override
    public Page<OrderStateRecordEntity> recordPage(OrderStateRecordQuery query) {
        Page<OrderStateRecordDO> page = orderStateRecordDAO.selectPage(RepositorySupport.page(query), orderStateRecordDAO.getLw(query));
        return TransferUtils.transferPage(page, OrderStateRecordEntity.class);
    }

    @Override
    public List<OrderStateRecordEntity> recordListByOrderNo(String orderNo) {
        OrderStateRecordQuery query = new OrderStateRecordQuery();
        query.setOrderNo(orderNo);
        List<OrderStateRecordDO> list = orderStateRecordDAO.selectList(orderStateRecordDAO.getLw(query)
                .orderByAsc(OrderStateRecordDO::getCreateTime)
                .orderByAsc(OrderStateRecordDO::getId));
        return TransferUtils.transfers(list, OrderStateRecordEntity.class);
    }

    @Override
    public List<String> orderNoList(OrderQuery orderQuery) {
        return listOneField(orderDAO, orderDAO.getLw(orderQuery), OrderDO::getOrderNo);
    }

    @Override
    public Set<Long> purchasedStoreGoodsIds(Long memberId, List<Long> storeGoodsIdList) {
        if (memberId == null || CollUtil.isEmpty(storeGoodsIdList)) {
            return Set.of();
        }
        List<Long> goodsIds = storeGoodsIdList.stream().filter(Objects::nonNull).distinct().toList();
        if (goodsIds.isEmpty()) {
            return Set.of();
        }
        // 支付过即算买过 (退款不回退); 铺货行按 store_spu_id 逗号集合 find_in_set 匹配, 禁 like
        List<OrderDO> orders = orderDAO.selectList(new BaseLambdaQueryWrapper<OrderDO>()
                .eq(OrderDO::getMemberId, memberId)
                .in(OrderDO::getOrderState, VALID_PAID_STATES)
                .and(wrapper -> goodsIds.forEach(goodsId -> wrapper.or()
                        .apply("find_in_set({0}, store_spu_id)", goodsId))));
        Set<Long> purchased = new HashSet<>();
        for (OrderDO order : orders) {
            for (String id : StrUtil.nullToEmpty(order.getStoreSpuId()).split(",")) {
                Long goodsId = StrUtil.isBlank(id) ? null : NumberUtil.parseLong(id.trim(), null);
                if (goodsId != null) {
                    purchased.add(goodsId);
                }
            }
        }
        purchased.retainAll(goodsIds);
        return purchased;
    }
}
