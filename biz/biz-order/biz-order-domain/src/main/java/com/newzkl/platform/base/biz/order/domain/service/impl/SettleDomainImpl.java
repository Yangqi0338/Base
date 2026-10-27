package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrder;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrderItem;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordDTO;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordItemDTO;
import com.newzkl.platform.base.biz.order.model.req.ReverseSettleCommand;
import com.newzkl.platform.base.biz.order.model.req.SettleOrderItemCommand;
import com.newzkl.platform.base.biz.order.model.req.SettleOrderNodeCommand;
import com.newzkl.platform.base.biz.order.model.req.SettleTypeListReq;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordItemQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordQuery;
import com.newzkl.platform.base.biz.order.model.res.RevokeWaitSettleRes;
import com.newzkl.platform.base.biz.order.model.res.ReverseSettleRes;
import com.newzkl.platform.base.biz.order.model.vo.ExecuteSettleRes;
import com.newzkl.platform.base.biz.order.model.vo.RefundSettleStateVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleOrderItemVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleOrderWaitVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleRecordItemVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleRecordVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 结算领域服务实现 (9402: settle_order/item + 按日结算单)
 *
 * <p>口径: 结算单只含货款/运费/退款 (不含服务费/优惠); 运费归供应商 (发货垫付);
 * 结算类型复用 ORDER_SUCCESS/RECEIVE/COMPLETE_DELAY, 不新增收货后N天档。</p>
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class SettleDomainImpl implements SettleDomain {

    /**
     * 结算场景: 正向
     */
    private static final int SCENE_FORWARD = 0;
    /**
     * 结算场景: 售后反向
     */
    private static final int SCENE_REVERSE = 1;
    /**
     * 结算状态: 待结算
     */
    private static final int STATE_PENDING = 0;
    /**
     * 结算状态: 已结算
     */
    private static final int STATE_SETTLED = 1;
    /**
     * 结算状态: 已撤销
     */
    private static final int STATE_REVOKED = 2;
    /**
     * 明细来源: 商品
     */
    private static final int SOURCE_GOODS = 0;
    /**
     * 明细来源: 运费
     */
    private static final int SOURCE_FREIGHT = 1;
    /**
     * 明细来源: 售后冲正
     */
    private static final int SOURCE_REVERSE = 2;

    private final SettleRepository settleRepository;
    private final LocalMessageApi localMessageApi;
    /**
     * 订单仓储 (仅用于 settle_order 建行时回填订单主键与下单时间快照)
     */
    private final OrderRepository orderRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveSettleOrderOnNode(SettleOrderNodeCommand command) {
        checkNodeCommand(command);
        if (SettleEnum.Node.CANCEL == command.getNode()) {
            revokeSettleOrder(command.getOrderNo(), command.getRemark());
            SettleOrder canceled = settleRepository.settleOrderByOrderScene(command.getOrderNo(), SCENE_FORWARD, 0L);
            return canceled == null ? null : canceled.getId();
        }
        SettleOrder settleOrder = settleRepository.settleOrderByOrderScene(command.getOrderNo(), SCENE_FORWARD, 0L);
        boolean isNew = settleOrder == null;
        if (isNew) {
            settleOrder = new SettleOrder();
        }
        settleOrder.setSupplierId(command.getSupplierId());
        settleOrder.setOrderNo(command.getOrderNo());
        settleOrder.setSettleScene(SCENE_FORWARD);
        settleOrder.setReverseRef(0L);
        if (isNew) {
            settleOrder.setSettleState(STATE_PENDING);
        }
        // 结算类型: 显式传入 > 存量快照 > 供应商当前配置
        Integer settleTypeCode = resolveSettleTypeCode(command.getSupplierId(), command.getSettleType(),
                settleOrder.getSettleType());
        settleOrder.setSettleType(settleTypeCode);
        settleOrder.setTriggerNode(command.getNode().getCode());
        settleOrder.setSettleDate(resolveSettleDate(command, settleOrder, settleTypeCode));
        if (StrUtil.isNotBlank(command.getRemark())) {
            settleOrder.setRemark(command.getRemark());
        }

        // 建行/补空: 落订单主键与下单时间快照, 供结算明细出参直读
        fillOrderSnapshot(settleOrder);
        Long settleOrderId = settleRepository.settleOrderSave(settleOrder);
        settleOrder.setId(settleOrderId);
        // 明细: 节点重放时按来源先删后建 (幂等)
        if (ObjectUtils.isNotEmpty(command.getItems())) {
            replaceOrderItems(settleOrder, command.getItems());
        }
        // 汇总金额并由 item 回填订单级金额
        rebuildOrderAmounts(settleOrder);
        settleRepository.settleOrderSave(settleOrder);
        // 已有归属日期 → 追加到对应日期结算单
        if (settleOrder.getSettleDate() != null) {
            appendSettlement(settleOrder);
        }
        return settleOrderId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void appendSettlement(SettleOrder settleOrder) {
        if (settleOrder == null || settleOrder.getSupplierId() == null || settleOrder.getSettleDate() == null) {
            return;
        }
        SettleRecordDTO settleRecord = ensureSettleRecord(settleOrder.getSupplierId(), settleOrder.getSettleDate(),
                SCENE_REVERSE == settleOrder.getSettleScene() ? SettleEnum.RecordType.REVERSE : SettleEnum.RecordType.NORMAL);
        rebuildSettleRecord(settleRecord, settleOrder.getSupplierId(), settleOrder.getSettleDate(), settleOrder.getSettleScene());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SettleRecordVO createEmptySettleRecord(Long supplierId, LocalDate settleDate, SettleEnum.RecordType recordType) {
        ThrowsException.isTrue(supplierId == null || settleDate == null, BaseErrorCode.PARAM, "供应商/结算日期不能为空");
        SettleRecordDTO exist = settleRepository.settleRecordBySupplierAndDate(supplierId, settleDate, recordType);
        if (exist != null) {
            return TransferUtils.transfer(exist, SettleRecordVO.class);
        }
        SettleRecordDTO settleRecord = createEmptyRecordDTO(supplierId, settleDate, recordType);
        return TransferUtils.transfer(settleRecord, SettleRecordVO.class);
    }

    /**
     * 创建空结算单 DTO (无则建, 供 appendSettlement 复用)
     *
     * @param supplierId 供应商ID
     * @param settleDate 归属结算日
     * @param recordType 结算单类型
     * @return 结算单 DTO
     */
    private SettleRecordDTO createEmptyRecordDTO(Long supplierId, LocalDate settleDate, SettleEnum.RecordType recordType) {
        SettleRecordDTO settleRecord = new SettleRecordDTO();
        settleRecord.setId(SnowflakeGenerator.getSnowflakeId());
        settleRecord.setCode(generateSettleRecordCode());
        settleRecord.setSupplierId(supplierId);
        settleRecord.setSettleDate(settleDate);
        settleRecord.setSettleTime(settleDate.atStartOfDay());
        settleRecord.setRecordType(recordType);
        settleRecord.setSettleMoney(Money.ZERO);
        settleRecord.setGoodsAmount(Money.ZERO);
        settleRecord.setFreightAmount(Money.ZERO);
        settleRecord.setRefundAmount(Money.ZERO);
        settleRecord.setSettleGoodsNum(0);
        try {
            settleRepository.settleRecordSave(settleRecord);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            // 唯一键 (supplier_id, settle_date, record_type) 兜底: 并发/重放时复用已存在单
            SettleRecordDTO existRecord = settleRepository.settleRecordBySupplierAndDate(supplierId, settleDate, recordType);
            if (existRecord != null) {
                return existRecord;
            }
            throw e;
        }
        return settleRecord;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExecuteSettleRes settleSettleRecord(Long settleRecordId) {
        ExecuteSettleRes res = new ExecuteSettleRes();
        SettleRecordVO settleRecordVO = settleRepository.settleRecordVO(settleRecordId);
        if (settleRecordVO == null) {
            return res;
        }
        SettleOrder stub = new SettleOrder();
        stub.setSupplierId(settleRecordVO.getSupplierId());
        stub.setSettleDate(settleRecordVO.getSettleDate());
        stub.setSettleScene(SettleEnum.RecordType.REVERSE.getCode().equals(settleRecordVO.getRecordType())
                ? SCENE_REVERSE : SCENE_FORWARD);
        appendSettlement(stub);
        SettleRecordVO refreshed = settleRepository.settleRecordVO(settleRecordId);
        List<SettleOrder> orders = settleRepository.settleOrderListBySupplierDate(refreshed.getSupplierId(),
                refreshed.getSettleDate(), stub.getSettleScene());
        List<Long> orderIds = orders.stream()
                .filter(order -> STATE_PENDING == order.getSettleState())
                .map(SettleOrder::getId)
                .collect(Collectors.toList());
        // 幂等: 该日期已无待结算订单(重复 job/重放)时不得再次打款
        if (orderIds.isEmpty()) {
            res.setSettleRecordCode(refreshed.getCode());
            res.setSettleMoneyTotal(Money.ZERO);
            return res;
        }
        LocalDateTime settleTime = LocalDateTime.now();
        settleRepository.settleOrderEditSettleState(orderIds, STATE_SETTLED, settleRecordId, settleTime);
        localMessageApi.publishSettleDone(settleRecordId, refreshed.getSupplierId(), refreshed.getSettleMoney(), settleTime);
        res.setSettleRecordCode(refreshed.getCode());
        res.setSettleMoneyTotal(refreshed.getSettleMoney());
        return res;
    }

    @Override
    public Page<SettleRecordVO> settleRecordVOList(SettleRecordQuery settleRecordQuery) {
        return settleRepository.settleRecordVOList(settleRecordQuery);
    }

    @Override
    public Page<SettleRecordItemVO> settleRecordItemPage(SettleRecordItemQuery settleRecordItemQuery) {
        return TransferUtils.transferPage(settleRepository.settleRecordItemPage(settleRecordItemQuery), SettleRecordItemVO::new);
    }

    @Override
    public SettleRecordVO settleRecordVO(Long settleRecordId) {
        return settleRepository.settleRecordVO(settleRecordId);
    }

    @Override
    public List<SettleOrderItemVO> settleOrderItemList(Long settleOrderId) {
        return TransferUtils.transfers(settleRepository.settleOrderItemList(settleOrderId), SettleOrderItemVO.class);
    }

    @Override
    public List<SettleOrderWaitVO> settleTypeList(SettleTypeListReq settleTypeListReq) {
        return settleRepository.settleTypeList(settleTypeListReq);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int revokeSettleOrder(String orderNo, String remark) {
        SettleOrder settleOrder = settleRepository.settleOrderByOrderScene(orderNo, SCENE_FORWARD, 0L);
        if (settleOrder == null || STATE_PENDING != settleOrder.getSettleState()) {
            return 0;
        }
        settleOrder.setSettleState(STATE_REVOKED);
        settleOrder.setRemark(StrUtil.blankToDefault(remark, "订单取消/售后撤销"));
        settleRepository.settleOrderSave(settleOrder);
        if (settleOrder.getSettleDate() != null) {
            appendSettlement(settleOrder);
        }
        return 1;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReverseSettleRes createReverseSettle(ReverseSettleCommand command) {
        checkReverseSettleCommand(command);
        SettleOrder exist = settleRepository.settleOrderByOrderScene(command.getOrderNo(), SCENE_REVERSE, command.getRefundId());
        if (exist != null) {
            return ReverseSettleRes.existed(exist.getId(), toEpochMilli(exist.getSettleDate()));
        }
        SettleOrder forward = settleRepository.settleOrderByOrderScene(command.getOrderNo(), SCENE_FORWARD, 0L);
        LocalDate settleDate = LocalDate.now().plusDays(1);
        SettleOrder settleOrder = new SettleOrder();
        settleOrder.setSupplierId(command.getSupplierId());
        settleOrder.setOrderNo(command.getOrderNo());
        settleOrder.setSettleScene(SCENE_REVERSE);
        settleOrder.setReverseRef(command.getRefundId());
        settleOrder.setRefundId(command.getRefundId());
        settleOrder.setSettleDate(settleDate);
        settleOrder.setSettleType(forward == null || forward.getSettleType() == null
                ? EarningsEnum.SettleType.RECEIVE.getCode() : forward.getSettleType());
        settleOrder.setTriggerNode(SettleEnum.Node.REFUND.getCode());
        settleOrder.setSettleState(STATE_PENDING);
        settleOrder.setSourceSettleRecordId(command.getSourceSettleRecordId());
        settleOrder.setRefundState(command.getRefundState() == null ? RefundEnum.State.SUCCESS : command.getRefundState());

        // 反向行同样落订单快照, 明细接口按 type=2 查时出参字段齐全
        fillOrderSnapshot(settleOrder);
        Long settleOrderId = settleRepository.settleOrderSave(settleOrder);
        settleOrder.setId(settleOrderId);
        SettleOrderItemCommand reverseItem = new SettleOrderItemCommand();
        reverseItem.setSpuId(command.getSpuId());
        reverseItem.setSkuId(command.getSkuId());
        reverseItem.setSkuOrderId(command.getSkuOrderId());
        reverseItem.setSkuCount(command.getSkuCount() == null ? 1 : command.getSkuCount());
        reverseItem.setItemSource(SOURCE_REVERSE);
        reverseItem.setRefundAmount(command.getReverseAmount());
        reverseItem.setRefundId(command.getRefundId());
        replaceOrderItems(settleOrder, List.of(reverseItem));
        rebuildOrderAmounts(settleOrder);
        settleRepository.settleOrderSave(settleOrder);
        appendSettlement(settleOrder);
        return ReverseSettleRes.created(settleOrderId, toEpochMilli(settleDate));
    }

    @Override
    public RefundSettleStateVO queryRefundSettleState(String orderNo, Long skuId) {
        RefundSettleStateVO stateVO = new RefundSettleStateVO();
        if (StrUtil.isBlank(orderNo)) {
            stateVO.setState(SettleEnum.State.NONE);
            stateVO.setMessage("交易单号为空");
            return stateVO;
        }
        List<SettleOrder> orders = settleRepository.settleOrderListByOrderNo(orderNo);
        SettleOrder forward = orders.stream()
                .filter(order -> SCENE_FORWARD == order.getSettleScene())
                .findFirst()
                .orElse(null);
        SettleOrder reverse = orders.stream()
                .filter(order -> SCENE_REVERSE == order.getSettleScene() && STATE_PENDING == order.getSettleState())
                .findFirst()
                .orElse(null);
        stateVO.setReverseWaitSettleId(reverse == null ? null : reverse.getId());
        if (forward == null || STATE_REVOKED == forward.getSettleState()) {
            stateVO.setState(SettleEnum.State.NONE);
            stateVO.setRevocable(false);
            stateVO.setMessage("无待结算/结算记录");
            return stateVO;
        }
        if (STATE_SETTLED == forward.getSettleState()) {
            stateVO.setState(SettleEnum.State.SETTLED);
            stateVO.setSettleRecordId(forward.getSettleRecordId());
            stateVO.setRevocable(false);
            stateVO.setMessage("已生成结算单, 售后需生成次日反向结算单");
            return stateVO;
        }
        // 待结算: 该 SKU 仍存在商品明细才可撤销
        boolean skuPending = settleRepository.settleOrderItemList(forward.getId()).stream()
                .anyMatch(item -> SOURCE_GOODS == item.getItemSource() && (skuId == null || skuId.equals(item.getSkuId())));
        if (!skuPending) {
            stateVO.setState(SettleEnum.State.NONE);
            stateVO.setRevocable(false);
            stateVO.setMessage("该 SKU 无待结算明细");
            return stateVO;
        }
        stateVO.setState(SettleEnum.State.WAIT_SETTLE);
        stateVO.setWaitSettleId(forward.getId());
        stateVO.setWaitSettleType(SOURCE_GOODS);
        stateVO.setRevocable(true);
        stateVO.setMessage("待结算, 可撤销该 SKU 明细");
        return stateVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RevokeWaitSettleRes revokeWaitSettle(String orderNo, Long skuId) {
        RevokeWaitSettleRes res = new RevokeWaitSettleRes();
        if (StrUtil.isBlank(orderNo) || skuId == null) {
            res.setMessage("交易单号或 SKU 为空, 无需撤销");
            return res;
        }
        SettleOrder forward = settleRepository.settleOrderByOrderScene(orderNo, SCENE_FORWARD, 0L);
        if (forward == null) {
            res.setMessage("无待结算记录");
            return res;
        }
        if (STATE_SETTLED == forward.getSettleState()) {
            res.setHasSettleRecord(true);
            res.setSettleRecordId(forward.getSettleRecordId());
            res.setNeedReverseSettle(true);
            res.setMessage("已结算, 需生成次日反向结算单");
            return res;
        }
        if (STATE_REVOKED == forward.getSettleState()) {
            res.setMessage("已撤销");
            return res;
        }
        int deleted = settleRepository.settleOrderItemDeleteBySku(forward.getId(), skuId);
        res.setRevokedCount(deleted);
        rebuildOrderAmounts(forward);
        List<SettleOrderItem> remainItems = settleRepository.settleOrderItemList(forward.getId());
        if (ObjectUtil.isEmpty(remainItems)) {
            forward.setSettleState(STATE_REVOKED);
            forward.setRemark("售后撤销全部明细");
        }
        settleRepository.settleOrderSave(forward);
        if (forward.getSettleDate() != null) {
            appendSettlement(forward);
        }
        res.setHasSettleRecord(false);
        res.setNeedReverseSettle(false);
        res.setMessage(deleted > 0 ? "已撤销该 SKU 待结算明细" : "无可撤销明细");
        return res;
    }

    /**
     * 生成结算单号 (可覆写便于单测)
     *
     * @return 结算单号
     */
    protected String generateSettleRecordCode() {
        return BusinessCodeUtil.generate(BusinessType.SETTLE_RECORD);
    }

    // ==================== 内部实现 ====================

    /**
     * 回填订单主键与下单时间快照
     *
     * <p>仅在快照列尚未落值时按交易单号读 order 补齐; 已有值不覆盖, 保证节点重放幂等。
     * 查不到订单时静默跳过, 不阻断结算主流程。</p>
     *
     * @param settleOrder 待结算订单
     */
    private void fillOrderSnapshot(SettleOrder settleOrder) {
        if (settleOrder == null || (settleOrder.getOrderId() != null && settleOrder.getCreateOrderTime() != null)
                || StrUtil.isBlank(settleOrder.getOrderNo())) {
            return;
        }
        OrderQuery query = new OrderQuery();
        query.setOrderNo(settleOrder.getOrderNo());
        OrderDTO order = orderRepository.order(query);
        if (order == null) {
            return;
        }
        settleOrder.setOrderId(order.getId());
        settleOrder.setCreateOrderTime(order.getCreateTime());
    }

    /**
     * 计算归属结算日
     *
     * <p>收货即结=收货日; 完成即结=完成日; 完成后N天=完成日+N日; 其余节点保持空 (不参与 job)。</p>
     *
     * @param command    节点入参
     * @param settleOrder 存量待结算订单
     * @param settleType  结算类型
     * @return 归属结算日; null=未到期
     */
    private LocalDate resolveSettleDate(SettleOrderNodeCommand command, SettleOrder settleOrder, Integer settleType) {
        LocalDate nodeDate = command.getNodeTime() == null ? LocalDate.now() : command.getNodeTime().toLocalDate();
        LocalDate existDate = settleOrder.getSettleDate();
        if (SettleEnum.Node.RECEIVE == command.getNode()
                && EarningsEnum.SettleType.RECEIVE.getCode().equals(settleType)) {
            return nodeDate;
        }
        if (SettleEnum.Node.COMPLETE == command.getNode()) {
            if (EarningsEnum.SettleType.ORDER_SUCCESS.getCode().equals(settleType)) {
                return nodeDate;
            }
            if (EarningsEnum.SettleType.COMPLETE_DELAY.getCode().equals(settleType)) {
                Integer delayDay = resolveDelayDay(command.getSupplierId());
                return nodeDate.plusDays(delayDay == null || delayDay < 0 ? 0 : delayDay);
            }
            // RECEIVE 类型但未在收货节点落库 (补数据/重放): 以完成日兜底
            return existDate == null ? nodeDate : existDate;
        }
        return existDate;
    }

    /**
     * 解析结算类型编码
     *
     * @param supplierId 供应商ID
     * @param explicit   显式传入类型
     * @param existType  存量快照类型
     * @return 结算类型编码 (0 完成即结 / 1 收货即结 / 2 完成后N天)
     */
    private Integer resolveSettleTypeCode(Long supplierId, EarningsEnum.SettleType explicit, Integer existType) {
        if (explicit != null) {
            return explicit.getCode();
        }
        if (existType != null) {
            return existType;
        }
        SettlementConfigVO config = settleRepository.querySupplierSettlementConfig(supplierId);
        if (config != null && config.getOrderType() != null) {
            return config.getOrderType().getCode();
        }
        // 无配置兜底: 收货即结
        return EarningsEnum.SettleType.RECEIVE.getCode();
    }

    /**
     * 解析供应商"完成后N天"的 N
     *
     * @param supplierId 供应商ID
     * @return 延迟天数; null=未配置
     */
    private Integer resolveDelayDay(Long supplierId) {
        SettlementConfigVO config = settleRepository.querySupplierSettlementConfig(supplierId);
        return config == null ? null : config.getOrderTypeDay();
    }

    /**
     * 按来源替换待结算订单明细 (节点重放幂等)
     *
     * @param settleOrder 待结算订单
     * @param commands    明细入参
     */
    private void replaceOrderItems(SettleOrder settleOrder, List<SettleOrderItemCommand> commands) {
        Map<Integer, List<SettleOrderItemCommand>> bySource = commands.stream()
                .collect(Collectors.groupingBy(item -> item.getItemSource() == null ? SOURCE_GOODS : item.getItemSource()));
        for (Map.Entry<Integer, List<SettleOrderItemCommand>> entry : bySource.entrySet()) {
            boolean goodsBySku = SOURCE_GOODS == entry.getKey()
                    && entry.getValue().stream().allMatch(item -> item.getSkuId() != null);
            if (goodsBySku) {
                // 商品明细按 SKU 增量替换: 拆单发货/分批收货完成时, 后一批不能覆盖前一批 SKU 明细
                entry.getValue().stream().map(SettleOrderItemCommand::getSkuId).distinct()
                        .forEach(skuId -> settleRepository.settleOrderItemDeleteBySku(settleOrder.getId(), skuId));
            } else {
                Long refundId = SOURCE_REVERSE == entry.getKey() ? firstRefundId(entry.getValue()) : null;
                settleRepository.settleOrderItemDeleteBySource(settleOrder.getId(), entry.getKey(), refundId);
            }
            List<SettleOrderItem> items = new ArrayList<>();
            for (SettleOrderItemCommand command : entry.getValue()) {
                SettleOrderItem item = new SettleOrderItem();
                item.setId(SnowflakeGenerator.getSnowflakeId());
                item.setSettleOrderId(settleOrder.getId());
                item.setOrderNo(settleOrder.getOrderNo());
                item.setSkuOrderId(command.getSkuOrderId());
                item.setSkuOrderNo(command.getSkuOrderNo());
                item.setSpuId(command.getSpuId());
                item.setSkuId(command.getSkuId());
                item.setSpuName(command.getSpuName());
                item.setSkuName(command.getSkuName());
                item.setSkuAttr(command.getSkuAttr());
                item.setSpuImg(command.getSpuImg());
                item.setItemSource(command.getItemSource() == null ? SOURCE_GOODS : command.getItemSource());
                item.setSkuCount(command.getSkuCount() == null ? 0 : command.getSkuCount());
                item.setUnitPrice(command.getUnitPrice() == null ? Money.ZERO : command.getUnitPrice());
                item.setGoodsAmount(command.getGoodsAmount() == null ? Money.ZERO : command.getGoodsAmount());
                item.setFreightAmount(command.getFreightAmount() == null ? Money.ZERO : command.getFreightAmount());
                item.setRefundAmount(command.getRefundAmount() == null ? Money.ZERO : command.getRefundAmount());
                item.setRefundId(command.getRefundId() == null ? 0L : command.getRefundId());
                Money settleMoney = command.getSettleMoney();
                if (settleMoney == null || settleMoney.isNull()) {
                    settleMoney = item.getGoodsAmount().add(item.getFreightAmount()).subtract(item.getRefundAmount());
                }
                item.setSettleMoney(settleMoney);
                items.add(item);
            }
            settleRepository.settleOrderItemSaveBatch(items);
        }
    }

    /**
     * 取冲正明细中的售后单ID
     *
     * @param commands 冲正明细入参
     * @return 首个非空售后单ID
     */
    private Long firstRefundId(List<SettleOrderItemCommand> commands) {
        return commands.stream()
                .map(SettleOrderItemCommand::getRefundId)
                .filter(ObjectUtil::isNotEmpty)
                .findFirst()
                .orElse(null);
    }

    /**
     * 按明细重算待结算订单汇总金额
     *
     * @param settleOrder 待结算订单
     */
    private void rebuildOrderAmounts(SettleOrder settleOrder) {
        List<SettleOrderItem> items = settleRepository.settleOrderItemList(settleOrder.getId());
        Money goodsAmount = Money.sumBy(items, SettleOrderItem::getGoodsAmount);
        Money freightAmount = Money.sumBy(items, SettleOrderItem::getFreightAmount);
        Money refundAmount = Money.sumBy(items, SettleOrderItem::getRefundAmount);
        Money settleMoney = Money.sumBy(items, SettleOrderItem::getSettleMoney);
        int skuCount = items.stream()
                .filter(item -> item.getSkuCount() != null)
                .mapToInt(SettleOrderItem::getSkuCount)
                .sum();
        settleOrder.setGoodsAmount(goodsAmount);
        settleOrder.setFreightAmount(freightAmount);
        settleOrder.setRefundAmount(refundAmount);
        settleOrder.setSettleMoney(settleMoney);
        settleOrder.setSkuCount(skuCount);
    }

    /**
     * 确保结算单存在 (无则建空单)
     *
     * @param supplierId 供应商ID
     * @param settleDate 归属结算日
     * @param recordType 结算单类型
     * @return 结算单 DTO
     */
    private SettleRecordDTO ensureSettleRecord(Long supplierId, LocalDate settleDate, SettleEnum.RecordType recordType) {
        SettleRecordDTO exist = settleRepository.settleRecordBySupplierAndDate(supplierId, settleDate, recordType);
        if (exist != null) {
            return exist;
        }
        return createEmptyRecordDTO(supplierId, settleDate, recordType);
    }

    /**
     * 重构结算单: 单头金额 + 类型×SPU 明细 (由待结算订单与订单明细重算)
     *
     * @param settleRecord 结算单
     * @param supplierId   供应商ID
     * @param settleDate   归属结算日
     * @param settleScene  结算场景
     */
    private void rebuildSettleRecord(SettleRecordDTO settleRecord, Long supplierId, LocalDate settleDate, Integer settleScene) {
        List<SettleOrder> orders = settleRepository.settleOrderListBySupplierDate(supplierId, settleDate, settleScene);
        Money goodsAmount = Money.ZERO;
        Money freightAmount = Money.ZERO;
        Money refundAmount = Money.ZERO;
        Money settleMoney = Money.ZERO;
        int goodsNum = 0;
        Long reverseOfRecordId = null;
        Map<String, SettleRecordItemDTO> itemMap = new LinkedHashMap<>();
        for (SettleOrder order : orders) {
            goodsAmount = goodsAmount.add(order.getGoodsAmount());
            freightAmount = freightAmount.add(order.getFreightAmount());
            refundAmount = refundAmount.add(order.getRefundAmount());
            settleMoney = settleMoney.add(order.getSettleMoney());
            goodsNum = goodsNum + (order.getSkuCount() == null ? 0 : order.getSkuCount());
            if (reverseOfRecordId == null && SCENE_REVERSE == settleScene) {
                reverseOfRecordId = order.getSourceSettleRecordId();
            }
            for (SettleOrderItem item : settleRepository.settleOrderItemList(order.getId())) {
                String key = item.getItemSource() + "#" + item.getSpuId();
                SettleRecordItemDTO recordItem = itemMap.computeIfAbsent(key, k -> {
                    SettleRecordItemDTO dto = new SettleRecordItemDTO();
                    dto.setSettleRecordId(settleRecord.getId());
                    dto.setSettleSource(item.getItemSource());
                    dto.setSpuId(item.getSpuId());
                    dto.setSpuName(item.getSpuName());
                    dto.setSpuImg(item.getSpuImg());
                    dto.setGoodsNum(0);
                    dto.setGoodsAmount(Money.ZERO);
                    dto.setFreightAmount(Money.ZERO);
                    dto.setRefundAmount(Money.ZERO);
                    dto.setSettleMoney(Money.ZERO);
                    return dto;
                });
                recordItem.setGoodsNum(recordItem.getGoodsNum() + (item.getSkuCount() == null ? 0 : item.getSkuCount()));
                recordItem.setGoodsAmount(recordItem.getGoodsAmount().add(item.getGoodsAmount()));
                recordItem.setFreightAmount(recordItem.getFreightAmount().add(item.getFreightAmount()));
                recordItem.setRefundAmount(recordItem.getRefundAmount().add(item.getRefundAmount()));
                recordItem.setSettleMoney(recordItem.getSettleMoney().add(item.getSettleMoney()));
            }
        }
        settleRecord.setSettleDate(settleDate);
        settleRecord.setSettleTime(settleDate.atStartOfDay());
        settleRecord.setGoodsAmount(goodsAmount);
        settleRecord.setFreightAmount(freightAmount);
        settleRecord.setRefundAmount(refundAmount);
        settleRecord.setSettleMoney(settleMoney);
        settleRecord.setSettleGoodsNum(goodsNum);
        if (settleRecord.getCode() == null) {
            settleRecord.setCode(generateSettleRecordCode());
        }
        if (SCENE_REVERSE == settleScene && reverseOfRecordId != null) {
            settleRecord.setReverseOfRecordId(reverseOfRecordId);
        }
        settleRepository.settleRecordEdit(settleRecord);
        settleRepository.settleRecordItemDeleteByRecordId(settleRecord.getId());
        settleRepository.settleRecordItemSaveBatch(new ArrayList<>(itemMap.values()));
        // 回填待结算订单所属结算单 (未结算也可追溯)
        List<Long> orderIds = orders.stream().map(SettleOrder::getId).collect(Collectors.toList());
        settleRepository.settleOrderEditRecordId(orderIds, settleRecord.getId());
    }

    /**
     * 毫秒时间戳 (归属日期 0 点)
     *
     * @param date 日期
     * @return 毫秒; null=null
     */
    private Long toEpochMilli(LocalDate date) {
        return date == null ? null : date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    /**
     * 校验节点入参
     *
     * @param command 节点入参
     */
    private void checkNodeCommand(SettleOrderNodeCommand command) {
        ThrowsException.isTrue(command == null || StrUtil.isBlank(command.getOrderNo()), BaseErrorCode.PARAM, "交易单号不能为空");
        ThrowsException.isTrue(command.getNode() == null, BaseErrorCode.PARAM, "结算节点不能为空");
        ThrowsException.isTrue(command.getSupplierId() == null, BaseErrorCode.PARAM, "供应商不能为空");
    }

    /**
     * 校验反向结算入参
     *
     * @param command 反向结算入参
     */
    private void checkReverseSettleCommand(ReverseSettleCommand command) {
        ThrowsException.isTrue(command == null || StrUtil.isBlank(command.getOrderNo()), BaseErrorCode.PARAM, "交易单号不能为空");
        ThrowsException.isTrue(command.getSupplierId() == null || command.getRefundId() == null, BaseErrorCode.PARAM, "供应商/售后单不能为空");
        ThrowsException.isTrue(command.getReverseAmount() == null || command.getReverseAmount().isNull() || !command.getReverseAmount().greaterThanZero(), BaseErrorCode.PARAM, "冲正金额必须大于 0");
    }

    @Override
    public boolean hasFreightSettled(String orderNo) {
        if (StrUtil.isBlank(orderNo)) {
            return false;
        }
        // 运费明细落在 settle_order_item(source=1), settle_order 本身无来源列, 故按明细判定
        for (SettleOrder settleOrder : settleRepository.settleOrderListByOrderNo(orderNo)) {
            if (settleOrder == null || settleOrder.getId() == null) {
                continue;
            }
            boolean hasFreight = settleRepository.settleOrderItemList(settleOrder.getId()).stream()
                    .anyMatch(item -> item != null && Integer.valueOf(1).equals(item.getItemSource()));
            if (hasFreight) {
                return true;
            }
        }
        return false;
    }
}
