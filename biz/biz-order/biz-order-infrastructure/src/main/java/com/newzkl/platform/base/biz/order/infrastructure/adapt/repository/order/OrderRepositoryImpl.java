package com.newzkl.platform.base.biz.order.infrastructure.adapt.repository.order;

import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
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
import com.newzkl.platform.base.common.core.model.enums.EvidenceStateEnum;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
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
 * @author muc_fang
 * @Description:
 * @date 2024/3/1211:11
 */
@Repository
@Slf4j
@RequiredArgsConstructor
public class OrderRepositoryImpl extends RepositorySupport implements OrderRepository {

    private static final Long TIME_OUT = 60L * 60;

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
     * SkuOrderDO 转 VO
     *
     * <p>模型收敛: 与 {@link #toDTO} 同口径, 出参经 @JsonUnwrapped 平铺保持前端契约</p>
     */
    private static SkuOrderVO toVO(SkuOrderDO skuOrderDO) {
        if (skuOrderDO == null) {
            return null;
        }
        SkuOrderVO skuOrderVO = TransferUtils.transfer(skuOrderDO, SkuOrderVO.class, null,
                new CopyOptions().setIgnoreError(true));
        skuOrderVO.setAmount(TransferUtils.transfer(skuOrderDO, OrderAmountVO.class));
        skuOrderVO.setSpuInfo(spuInfoOf(skuOrderDO));
        return skuOrderVO;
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
        orderDTO.setAmount(TransferUtils.transfer(orderDO, OrderAmountVO.class));
        return orderDTO;
    }

    /**
     * OrderDO 转 VO: 同 {@link #orderToDTO} 口径, SPU 快照挂 spuInfo
     */
    private static OrderVO orderToVO(OrderDO orderDO) {
        OrderVO orderVO = TransferUtils.transfer(orderDO, OrderVO.class);
        orderVO.setAmount(TransferUtils.transfer(orderDO, OrderAmountVO.class));
        return orderVO;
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
    public OrderAggVO orderAggVO(String orderNo) {
        OrderAggVO orderAggVO = new OrderAggVO();
        OrderDO orderDO = getOne(orderDAO, orderDAO.getKeyLw(orderNo));
        orderAggVO.setOrderVO(orderToVO(orderDO));
        // 子表关联键为 order_no, 交易单不存在时不可放行空条件查询(否则捞全表 sku_order)
        if (orderDO == null) {
            orderAggVO.setSkuOrderList(Collections.emptyList());
            return orderAggVO;
        }
        SkuOrderQuery skuOrderQuery = new SkuOrderQuery();
        skuOrderQuery.setOrderNo(orderDO.getOrderNo());
        List<SkuOrderDO> skuOrderDOS = skuOrderDAO.selectList(skuOrderDAO.getLw(skuOrderQuery));
        orderAggVO.setSkuOrderList(skuOrderDOS.stream().map(OrderRepositoryImpl::toVO).collect(Collectors.toList()));
        return orderAggVO;
    }

    @Override
    public int batchUpdateOrderState(List<String> orderNoList, OrderEnum.State sourceState, OrderEnum.State toState, OrderExt orderExt) {
        OrderDO orderDO = new OrderDO();
        if (toState == OrderEnum.State.CLOSE) {
            orderDO.setCloseTime(LocalDateTime.now());
        }
        OrderQuery query = new OrderQuery();
        query.setOrderNoList(orderNoList);
        query.setOrderState(sourceState);
        return orderDAO.update(orderDAO.getLw(query).toUpdate()
                .notEmptySet(OrderDO::getCloseTime, orderDO.getCloseTime())
                .notEmptySet(OrderDO::getOrderExt, orderExt)
                .append(OrderDO::getOrderStateLog, toState)
                .set(OrderDO::getOrderState, toState)
        );
    }

    @Override
    public int batchUpdateSkuOrderState(List<String> skuOrderNoList, OrderEnum.State from, OrderEnum.State to, SkuOrderCommand skuOrderCommand) {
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
    public List<OrderStateCheckDTO> checkOrderState(List<String> orderNoList) {
        return orderDAO.checkOrderState(orderNoList);
    }

    @Override
    public int skuOrderEditForRefundPass(List<String> skuOrderNoList) {
        if (CollUtil.isEmpty(skuOrderNoList)) {
            return 0;
        }
        return skuOrderDAO.skuOrderEditForRefundPass(skuOrderNoList, OrderEnum.State.CLOSE);
    }

    @Override
    public int skuOrderEditForRefundClose(List<String> skuOrderNoList) {
        if (CollUtil.isEmpty(skuOrderNoList)) {
            return 0;
        }
        SkuOrderQuery query = new SkuOrderQuery();
        query.setSkuOrderNoList(skuOrderNoList);
        return skuOrderDAO.update(skuOrderDAO.getLw(query).toUpdate()
                .set(SkuOrderDO::getRefundingCount, 0)
        );
    }

    @Override
    public int skuOrderSave(SkuOrderDTO skuOrderDTO, SkuOrderQuery skuOrderQuery) {
        SkuOrderDO skuOrderDO = orderAssembler.toDO(skuOrderDTO);
        if (skuOrderQuery != null) {
            return skuOrderDAO.update(skuOrderDO, skuOrderDAO.getLw(skuOrderQuery));
        } else {
            return skuOrderDAO.insert(skuOrderDO);
        }
    }

    @Override
    public int skuOrderSave(List<SkuOrderDTO> skuList) {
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
    public void updateOrderShip(String orderNo, ShipVO shipVo) {
        // shipVO 为 @JsonSerializable JSON 列, 须走实体更新触发 autofill 序列化;
        // wrapper.set 不经过 MetaObjectHandler, POJO 会被驱动按二进制序列化导致 JSON 列写入报错
        OrderDO orderDO = new OrderDO();
        orderDO.setShipVO(shipVo);
        orderDAO.update(orderDO, orderDAO.getKeyLw(orderNo));
    }

    @Override
    public List<OrderDTO> listDOByOrderStateAndUpdateTimeLessThan(OrderEnum.State orderState, LocalDateTime updateTime) {
        // 需要新增待支付时间，禁止使用updateTime不明动作更新时间来筛选 TODO
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOrderState(orderState);
        orderQuery.initSortField("updateTime", true);
//        orderQuery.setUpdateTime(updateTime);
        List<OrderDO> orderDOS = orderDAO.selectList(orderDAO.getLw(orderQuery));
        return TransferUtils.transfers(orderDOS, OrderRepositoryImpl::orderToDTO);
    }

    @Override
    public List<DeliverVO> deliverListByQuery(DeliverQuery deliverQuery) {
        return list(deliverDAO, deliverDAO.getLw(deliverQuery), DeliverVO.class);
    }

    @Override
    public List<DeliverVO> deliverListByOrderNo(String orderNo) {
        DeliverQuery deliverQuery = new DeliverQuery();
        deliverQuery.setOrderNo(orderNo);
        return deliverListByQuery(deliverQuery);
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
            throw new PlatformException(OrderErrorCode.NOT_EXISTS, "预支付订单缓存数据异常，请重新生成订单");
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
    public int markEvidence(Long orderId, EvidenceStateEnum state, String evidenceNo, String chainTxHash) {
        OrderQuery query = new OrderQuery();
        query.setOrderIdList(List.of(orderId));
        return orderDAO.update(orderDAO.getLw(query).toUpdate()
                .set(OrderDO::getEvidenceState, state)
                .set(OrderDO::getEvidenceNo, evidenceNo)
                .set(OrderDO::getChainTxHash, chainTxHash)
        );
    }
}
