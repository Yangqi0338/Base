package com.newzkl.platform.base.biz.order.domain.service.impl;

import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.domain.config.SettleCycleProperties;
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
import com.newzkl.platform.base.biz.order.model.req.query.SettleOrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordQuery;
import com.newzkl.platform.base.biz.order.model.res.ReverseSettleRes;
import com.newzkl.platform.base.biz.order.model.vo.ExecuteSettleRes;
import com.newzkl.platform.base.biz.order.model.vo.RefundSettleStateVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleOrderItemVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleOrderWaitVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleRecordItemVO;
import com.newzkl.platform.base.biz.order.model.res.SettleRecordRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
@Slf4j
public class SettleDomainImpl implements SettleDomain {

    /**
     * MONTH_ONLY 每月结算日的合法上限
     *
     * <p>取 28 而非 31: 配置填 29/30/31 时短月无该日, 一律钳到 28 以免结算日缺失。
     * 若君要"短月顺延至月末", 改 {@link #monthlyBillDay} 内的钳制即可。</p>
     */
    private static final int MAX_MONTH_DAY = 28;
    /**
     * 每月默认结算日
     */
    private static final int DEFAULT_MONTH_DAY = 1;

    private final SettleRepository settleRepository;
    private final LocalMessageApi localMessageApi;
    private final OrderRepository orderRepository;
    private final GoodsApi goodsApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveSettleOrderOnNode(SettleOrderNodeCommand command) {
        // 检查
        CommonUtil.validate(command);
        // 粒度为「订单 × SPU × 供应商」: 各组按自己供应商的账期配置独立建行并推算结算日。
        // 无明细的节点 (下单/支付) 分组为空 → 不建容器, 容器一律由首个产生金额的节点建。
        Map<String, List<SettleOrderItemCommand>> groups = new LinkedHashMap<>();
        for (SettleOrderItemCommand item : command.getItems()) {
            if (item.getSupplierId() == null) {
                item.setSupplierId(command.getSupplierId());
            }
            String key = item.getSupplierId() + "#" + item.getSpuId();
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(item);
        }
        Long firstId = null;
        for (List<SettleOrderItemCommand> groupItems : groups.values()) {
            SettleOrderItemCommand head = groupItems.get(0);
            Long settleOrderId = saveSettleOrderGroup(command, head.getSupplierId(), head.getSpuId(), groupItems);
            if (firstId == null) {
                firstId = settleOrderId;
            }
        }
        return firstId;
    }

    /**
     * 按 (供应商, SPU) 分组节点明细
     *
     * <p>明细未自带 supplierId 时回退命令顶层值 (现状一订单只有一个供应商)。
     * 无明细则返回空分组 —— 调用方据此不建容器。</p>
     *
     * @param command 节点入参
     * @return 分组键 → 该组明细
     */
    private Map<String, List<SettleOrderItemCommand>> groupBySupplierSpu(SettleOrderNodeCommand command) {
        Map<String, List<SettleOrderItemCommand>> groups = new LinkedHashMap<>();
        if (ObjectUtils.isEmpty(command.getItems())) {
            return groups;
        }
        for (SettleOrderItemCommand item : command.getItems()) {
            if (item.getSupplierId() == null) {
                item.setSupplierId(command.getSupplierId());
            }
            String key = item.getSupplierId() + "#" + item.getSpuId();
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(item);
        }
        return groups;
    }

    /**
     * 落一个 (供应商 × SPU) 组的待结算订单行
     *
     * @param command    节点入参
     * @param supplierId 该组供应商
     * @param spuId      该组 SPU
     * @param items      该组明细
     * @return 待结算订单行ID
     */
    private Long saveSettleOrderGroup(SettleOrderNodeCommand command, Long supplierId, Long spuId,
                                      List<SettleOrderItemCommand> items) {
        SettleOrder settleOrder = settleRepository.settleOrderBySupplierSpu(command.getOrderNo(), supplierId, spuId,
                SettleEnum.Scene.FORWARD, 0L);
        boolean isNew = settleOrder == null;
        if (isNew) {
            settleOrder = new SettleOrder();
        }
        settleOrder.setSupplierId(supplierId);
        settleOrder.setSpuId(spuId);
        settleOrder.setOrderNo(command.getOrderNo());
        settleOrder.setSettleScene(SettleEnum.Scene.FORWARD.getCode());
        settleOrder.setReverseRef(0L);
        if (isNew) {
            settleOrder.setSettled(CommonEnum.YesOrNo.NO);
        }
        // 结算类型: 显式传入 > 存量快照 > 供应商当前配置
        Integer settleTypeCode = resolveSettleTypeCode(supplierId, command.getSettleType(), settleOrder.getSettleType());
        settleOrder.setSettleType(settleTypeCode);
        settleOrder.setTriggerNode(command.getNode().getCode());
        if (StrUtil.isNotBlank(command.getRemark())) {
            settleOrder.setRemark(command.getRemark());
        }
        // 建行/补空: 落订单主键、下单与支付时间快照, 供结算明细出参直读
        fillOrderSnapshot(settleOrder);
        Long settleOrderId = settleRepository.settleOrderSave(settleOrder);
        settleOrder.setId(settleOrderId);
        // 明细: 节点重放时按来源先删后建 (幂等)
        replaceOrderItems(settleOrder, items);
        // 汇总金额并由 item 回填行级金额
        rebuildOrderAmounts(settleOrder);
        // 到期时刻 → 按该供应商账单周期推算计划结算时刻 (已定则不重算), 结算日取其日期部分
        LocalDateTime planSettleTime = resolveSettleTime(settleOrder,
                resolveDueTime(command, settleTypeCode), supplierId);
        settleOrder.setPlanSettleTime(planSettleTime);
        settleOrder.setSettleDate(planSettleTime == null ? null : planSettleTime.toLocalDate());
        settleRepository.settleOrderSave(settleOrder);
        // 已定结算日 → 追加到该结算日对应的结算单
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
        SettleEnum.Scene scene = SettleEnum.Scene.REVERSE.codeEquals(settleOrder.getSettleScene())
                ? SettleEnum.Scene.REVERSE : SettleEnum.Scene.FORWARD;
        SettleRecordDTO settleRecord = ensureSettleRecord(settleOrder.getSupplierId(), settleOrder.getSettleDate(),
                scene.recordType(), settleOrder.getPlanSettleTime());
        rebuildSettleRecord(settleRecord, settleOrder.getSupplierId(), settleOrder.getSettleDate(), scene);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SettleRecordRes createEmptySettleRecord(Long supplierId, LocalDate settleDate, SettleEnum.RecordType recordType) {
        ThrowsException.isTrue(supplierId == null || settleDate == null, BaseErrorCode.PARAM, "供应商/结算日期不能为空");
        SettleRecordDTO exist = settleRepository.settleRecordBySupplierAndDate(supplierId, settleDate, recordType);
        if (exist != null) {
            return TransferUtils.transfer(exist, SettleRecordRes.class);
        }
        SettleRecordDTO settleRecord = createEmptyRecordDTO(supplierId, settleDate, recordType, null);
        return TransferUtils.transfer(settleRecord, SettleRecordRes.class);
    }

    /**
     * 创建空结算单 DTO (无则建, 供 appendSettlement 复用)
     *
     * @param supplierId     供应商ID
     * @param settleDate     归属结算日
     * @param recordType     结算单类型
     * @param planSettleTime 计划结算时刻; null (无行上下文, 如 job 补建) 回退账单日零点
     * @return 结算单 DTO
     */
    private SettleRecordDTO createEmptyRecordDTO(Long supplierId, LocalDate settleDate, SettleEnum.RecordType recordType,
                                                 LocalDateTime planSettleTime) {
        SettleRecordDTO settleRecord = new SettleRecordDTO();
        settleRecord.setId(SnowflakeGenerator.getSnowflakeId());
        settleRecord.setCode(generateSettleRecordCode());
        settleRecord.setSupplierId(supplierId);
        settleRecord.setSettleDate(settleDate);
        // 结算时间: 未结算时是"计划结算时刻" (真实账期为账单日零点, 测试环境账期覆盖可精确到时分),
        // 结算执行时由 settleRecordMarkSettled 覆盖为实际时刻
        settleRecord.setSettleTime(planSettleTime == null ? settleDate.atStartOfDay() : planSettleTime);
        settleRecord.setRecordType(recordType);
        settleRecord.setSettled(CommonEnum.YesOrNo.NO);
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
        SettleRecordDTO settleRecord = settleRepository.settleRecordVO(settleRecordId);
        if (settleRecord == null) {
            return res;
        }
        // 已结算单直接回原值: 不得再 rebuild (会把金额改回未结状态), 更不得重复打款与重复发消息
        if (CommonEnum.YesOrNo.YES == settleRecord.getSettled()) {
            res.setSettleRecordCode(settleRecord.getCode());
            res.setSettleMoneyTotal(settleRecord.getSettleMoney());
            return res;
        }
        SettleEnum.Scene scene = SettleEnum.Scene.ofRecordType(settleRecord.getRecordType());
        SettleOrder stub = new SettleOrder();
        stub.setSupplierId(settleRecord.getSupplierId());
        stub.setSettleDate(settleRecord.getSettleDate());
        stub.setSettleScene(scene.getCode());
        appendSettlement(stub);
        SettleRecordDTO refreshed = settleRepository.settleRecordVO(settleRecordId);
        List<SettleOrder> orders = settleRepository.settleOrderListBySupplierDate(refreshed.getSupplierId(),
                refreshed.getSettleDate(), scene);
        List<Long> orderIds = orders.stream()
                .filter(order -> CommonEnum.YesOrNo.NO == order.getSettled())
                .map(SettleOrder::getId)
                .collect(Collectors.toList());
        // 幂等: 该结算日已无未结算行(重复 job/重放)时不得再次打款
        if (orderIds.isEmpty()) {
            res.setSettleRecordCode(refreshed.getCode());
            res.setSettleMoneyTotal(Money.ZERO);
            return res;
        }
        LocalDateTime settleTime = LocalDateTime.now();
        // 单头 CAS 是第一道门: 命中 0 行说明并发下已被他人结算, 本次不得打款、不得发消息;
        // 命中即把结算单的结算时间由"计划结算时刻"覆盖为实际结算时刻
        if (settleRepository.settleRecordMarkSettled(settleRecordId, settleTime) == 0) {
            res.setSettleRecordCode(refreshed.getCode());
            res.setSettleMoneyTotal(refreshed.getSettleMoney());
            return res;
        }
        // 行 CAS: 单头已由本事务占位, 行 CAS 失败属数据异常, 抛错回滚, 免得单头已置 YES 而行未结
        ThrowsException.isTrue(settleRepository.settleOrderMarkSettled(orderIds, settleRecordId, settleTime) == 0,
                BaseErrorCode.REPEAT, "结算行已被并发结算, 本次结算回滚");
        res.setSettleRecordCode(refreshed.getCode());
        res.setSettleMoneyTotal(refreshed.getSettleMoney());
        return res;
    }

    @Override
    public void publishSettleDone(Long settleRecordId, Long supplierId, Money settleAmount, Money depositAmount,
                                  LocalDateTime occurredAt) {
        localMessageApi.publishSettleDone(settleRecordId, supplierId, settleAmount, depositAmount, occurredAt,
                settleStoreIds(settleRecordId));
    }

    /**
     * 解析结算单涉及门店id列表
     *
     * <p>结算行为供应商维度一单跨门店, 按结算行关联交易单取归属门店去重;
     * 解析失败降级为空列表, 不阻断结算入账事件投递</p>
     *
     * @param settleRecordId 结算单主键
     * @return 涉及门店id列表(去重, 可为空列表)
     */
    private List<Long> settleStoreIds(Long settleRecordId) {
        try {
            SettleOrderQuery query = new SettleOrderQuery();
            query.setSettleRecordId(settleRecordId);
            List<String> orderNoList = settleRepository.settleOrderList(query).stream()
                    .map(SettleOrder::getOrderNo)
                    .filter(StrUtil::isNotBlank)
                    .distinct()
                    .toList();
            if (CollUtil.isEmpty(orderNoList)) {
                return List.of();
            }
            OrderQuery orderQuery = new OrderQuery();
            orderQuery.setOrderNoList(orderNoList);
            orderQuery.setNonPaged(true);
            return orderRepository.orderList(orderQuery).getRecords().stream()
                    .map(OrderDTO::getStoreId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();
        } catch (Exception e) {
            log.warn("结算事件门店维度解析失败, 降级空列表, settleRecordId={}", settleRecordId, e);
            return List.of();
        }
    }

    @Override
    public Page<SettleRecordRes> settleRecordVOList(SettleRecordQuery settleRecordQuery) {
        return TransferUtils.transferPage(settleRepository.settleRecordVOList(settleRecordQuery), SettleRecordRes.class);
    }

    @Override
    public Page<SettleRecordItemVO> settleRecordItemPage(SettleRecordItemQuery settleRecordItemQuery) {
        return TransferUtils.transferPage(settleRepository.settleRecordItemPage(settleRecordItemQuery), SettleRecordItemVO::new);
    }

    @Override
    public SettleRecordRes settleRecordVO(Long settleRecordId) {
        return TransferUtils.transfer(settleRepository.settleRecordVO(settleRecordId), SettleRecordRes.class);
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
    public ReverseSettleRes createReverseSettle(ReverseSettleCommand command) {
        checkReverseSettleCommand(command);
        SettleOrder forward = settleRepository.settleOrderBySupplierSpu(command.getOrderNo(), command.getSupplierId(),
                command.getSpuId(), SettleEnum.Scene.FORWARD, 0L);
        SettleOrder reverse = settleRepository.settleOrderBySupplierSpu(command.getOrderNo(), command.getSupplierId(),
                command.getSpuId(), SettleEnum.Scene.REVERSE, command.getRefundId());

        // 真幂等 (跨两条分流路径共用同一判据): 同 (售后单, SKU) 已冲正过就直接返回。
        // 缺了这道, 同一售后"先走未结算加冲正项、原单结算后重放走反向单"会把供应商扣两次。
        if (hasRefundItemOfSku(reverse, command.getRefundId(), command.getSkuId())) {
            return ReverseSettleRes.existed(reverse.getId(), toEpochMilli(reverse.getSettleDate()));
        }
        if (hasRefundItemOfSku(forward, command.getRefundId(), command.getSkuId())) {
            return ReverseSettleRes.existed(forward.getId(), toEpochMilli(forward.getSettleDate()));
        }
        if (forward == null) {
            // 无正向行即无账可冲 (尚未发货 / 未落结算容器), 静默返回
            return new ReverseSettleRes();
        }
        Money freight = prorateFreight(command);
        if (CommonEnum.YesOrNo.YES == forward.getSettled()) {
            // 原单已结算 → 另开反向结算单, 明细只出货款与运费两行负额
            return createReverseOrder(command, forward, reverse, freight);
        }
        // 原单未结算 → 直接在原结算单内加售后冲正项抵减
        return appendForwardReverseItem(command, forward, freight);
    }

    /**
     * 未结算分支: 往正向行加售后冲正项, 由原结算单内部抵减
     *
     * <p>冲正额含折算运费, 使同一笔售后无论走哪条路径, 供应商被扣总额相同。</p>
     *
     * @param command 售后入参
     * @param forward 正向待结算行 (未结算)
     * @param freight 按件数折算出的应冲运费 (正数)
     * @return 冲正结果
     */
    private ReverseSettleRes appendForwardReverseItem(ReverseSettleCommand command, SettleOrder forward, Money freight) {
        Money refundTotal = command.getReverseAmount().add(freight);
        SettleOrderItemCommand reverseItem = new SettleOrderItemCommand();
        reverseItem.setSupplierId(command.getSupplierId());
        reverseItem.setSpuId(command.getSpuId());
        reverseItem.setSkuId(command.getSkuId());
        reverseItem.setSkuOrderId(command.getSkuOrderId());
        reverseItem.setSkuCount(command.getSkuCount() == null ? 1 : command.getSkuCount());
        reverseItem.setItemSource(SettleEnum.ItemSource.REVERSE);
        reverseItem.setRefundAmount(refundTotal);
        reverseItem.setSettleMoney(Money.ZERO.subtract(refundTotal));
        reverseItem.setRefundId(command.getRefundId());
        fillItemSnapshot(reverseItem, command.getOrderNo(), command.getSkuId());

        replaceOrderItems(forward, List.of(reverseItem));
        rebuildOrderAmounts(forward);
        settleRepository.settleOrderSave(forward);
        if (forward.getSettleDate() != null) {
            appendSettlement(forward);
        }
        return ReverseSettleRes.created(forward.getId(), toEpochMilli(forward.getSettleDate()));
    }

    /**
     * 已结算分支: 另开反向结算单, 明细只出货款与运费两行且金额为负
     *
     * <p>两行 refundAmount 恒为 0 —— 冲正已体现在 goods / freight 的负值上,
     * 若再记 refund, {@code settleMoney = goods + freight - refund} 会重复扣减。</p>
     *
     * @param command      售后入参
     * @param forward      正向待结算行 (已结算, 仅取其结算类型与 SPU 审核时间)
     * @param existReverse 已存在的反向行 (同一售后单的多个 SKU 复用同一行); 无则 null
     * @param freight      按件数折算出的应冲运费 (正数); 为 0 时不生成运费行
     * @return 反向结算结果
     */
    private ReverseSettleRes createReverseOrder(ReverseSettleCommand command, SettleOrder forward,
                                                SettleOrder existReverse, Money freight) {
        SettleOrder reverse = existReverse;
        if (reverse == null) {
            reverse = new SettleOrder();
            reverse.setSupplierId(command.getSupplierId());
            reverse.setSpuId(command.getSpuId());
            reverse.setOrderNo(command.getOrderNo());
            reverse.setSettleScene(SettleEnum.Scene.REVERSE.getCode());
            reverse.setReverseRef(command.getRefundId());
            reverse.setRefundId(command.getRefundId());
            reverse.setSettleType(forward.getSettleType());
            reverse.setSpuAuditPassTime(forward.getSpuAuditPassTime());
            reverse.setTriggerNode(SettleEnum.Node.REFUND.getCode());
            reverse.setSettled(CommonEnum.YesOrNo.NO);
            reverse.setSourceSettleRecordId(command.getSourceSettleRecordId());
            reverse.setRefundState(command.getRefundState() == null ? RefundEnum.State.SUCCESS : command.getRefundState());
            fillOrderSnapshot(reverse);
            // 反向行次日到期, 再按该供应商账单周期推算计划结算时刻
            LocalDateTime reversePlan = resolveSettleTime(reverse, LocalDateTime.now().plusDays(1),
                    command.getSupplierId());
            reverse.setPlanSettleTime(reversePlan);
            reverse.setSettleDate(reversePlan == null ? null : reversePlan.toLocalDate());
            Long reverseId = settleRepository.settleOrderSave(reverse);
            reverse.setId(reverseId);
        }

        List<SettleOrderItemCommand> items = new ArrayList<>();
        items.add(negativeItem(command, SettleEnum.ItemSource.GOODS, command.getReverseAmount(), null));
        if (freight.greaterThanZero()) {
            items.add(negativeItem(command, SettleEnum.ItemSource.FREIGHT, null, freight));
        }
        replaceOrderItems(reverse, items);
        rebuildOrderAmounts(reverse);
        settleRepository.settleOrderSave(reverse);
        appendSettlement(reverse);
        return ReverseSettleRes.created(reverse.getId(), toEpochMilli(reverse.getSettleDate()));
    }

    /**
     * 反向明细构造: 金额一律取负
     *
     * @param command       售后入参
     * @param itemSource    明细来源 (货款 / 运费)
     * @param goodsAmount   货款冲正额 (正数, 内部取负); 非货款行传 null
     * @param freightAmount 运费冲正额 (正数, 内部取负); 非运费行传 null
     * @return 金额为负的明细入参
     */
    private SettleOrderItemCommand negativeItem(ReverseSettleCommand command, SettleEnum.ItemSource itemSource,
                                                Money goodsAmount, Money freightAmount) {
        SettleOrderItemCommand item = new SettleOrderItemCommand();
        item.setSupplierId(command.getSupplierId());
        item.setSpuId(command.getSpuId());
        item.setSkuId(command.getSkuId());
        item.setSkuOrderId(command.getSkuOrderId());
        item.setSkuCount(command.getSkuCount() == null ? 1 : command.getSkuCount());
        item.setItemSource(itemSource);
        item.setRefundId(command.getRefundId());
        Money negativeGoods = goodsAmount == null ? Money.ZERO : Money.ZERO.subtract(goodsAmount);
        Money negativeFreight = freightAmount == null ? Money.ZERO : Money.ZERO.subtract(freightAmount);
        item.setGoodsAmount(negativeGoods);
        item.setFreightAmount(negativeFreight);
        item.setRefundAmount(Money.ZERO);
        item.setSettleMoney(negativeGoods.add(negativeFreight));
        fillItemSnapshot(item, command.getOrderNo(), command.getSkuId());
        return item;
    }

    /**
     * 判断某行是否已含该 (售后单, SKU) 的冲正明细
     *
     * <p>售后入参只带货款冲正额, 运费由 {@link #prorateFreight} 另算, 故不可在入参上做幂等。</p>
     *
     * @param settleOrder 待结算行; null 直接返回 false
     * @param refundId    售后单ID
     * @param skuId       SKU ID; null 时不限定 SKU
     * @return 是否已冲正
     */
    private boolean hasRefundItemOfSku(SettleOrder settleOrder, Long refundId, Long skuId) {
        if (settleOrder == null || settleOrder.getId() == null) {
            return false;
        }
        return settleRepository.settleOrderItemList(settleOrder.getId()).stream()
                .anyMatch(item -> SettleEnum.ItemSource.REVERSE == item.getItemSource()
                        && Objects.equals(refundId, item.getRefundId())
                        && (skuId == null || Objects.equals(skuId, item.getSkuId())));
    }

    /**
     * 按件数占比折算该 SKU 应冲正的运费
     *
     * <p>售后入参只带货款冲正额 (供应商反向额 = 采购价 × 退款件数), 运费须回查正向该 SKU 明细推得:
     * 折算运费 = 正向该 SKU 运费 × 售后件数 / 正向件数 (分, 向下取整)。正向无该 SKU 明细、
     * 无运费或件数缺失时回 0, 调用方据此不生成运费行。</p>
     *
     * @param command 售后入参
     * @return 应冲正运费 (正数); 无则 ZERO
     */
    private Money prorateFreight(ReverseSettleCommand command) {
        Integer refundNum = command.getSkuCount();
        if (command.getSkuId() == null || refundNum == null || refundNum <= 0) {
            return Money.ZERO;
        }
        SettleOrderItem base = settleRepository.settleOrderItemListByOrderSku(command.getOrderNo(), command.getSkuId())
                .stream()
                .filter(item -> SettleEnum.ItemSource.GOODS == item.getItemSource())
                .filter(item -> !Money.isNull(item.getFreightAmount()) && item.getFreightAmount().greaterThanZero())
                .findFirst()
                .orElse(null);
        if (base == null || base.getSkuCount() == null || base.getSkuCount() <= 0) {
            return Money.ZERO;
        }
        long freight = base.getFreightAmount().getCent();
        if (refundNum >= base.getSkuCount()) {
            // 全额退时直接取全额, 避免整除丢分
            return Money.of(freight);
        }
        return Money.of(freight * refundNum / base.getSkuCount());
    }

    /**
     * 补明细的商品快照
     *
     * <p>售后入参不带商品名/主图/规格, 而反向单与冲正项都要在结算明细页展示;
     * 故回查正向该 SKU 明细补齐, 否则 settle_record_item 的 spuName 为空。</p>
     *
     * @param item    待补明细
     * @param orderNo 交易单号
     * @param skuId   SKU ID
     */
    private void fillItemSnapshot(SettleOrderItemCommand item, String orderNo, Long skuId) {
        if (item == null || StrUtil.isBlank(orderNo) || skuId == null) {
            return;
        }
        settleRepository.settleOrderItemListByOrderSku(orderNo, skuId).stream()
                .filter(exist -> SettleEnum.ItemSource.GOODS == exist.getItemSource())
                .filter(exist -> StrUtil.isNotBlank(exist.getSpuName()))
                .findFirst()
                .ifPresent(exist -> {
                    item.setSpuName(exist.getSpuName());
                    item.setSpuImg(exist.getSpuImg());
                    item.setSkuName(exist.getSkuName());
                    item.setSkuAttr(exist.getSkuAttr());
                });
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
        // 一订单已拆为多行 (订单 × SPU × 供应商), 须按 SKU 定位其所属正向行
        SettleOrder forward = locateForwardRowBySku(orders, skuId);
        SettleOrder reverse = orders.stream()
                .filter(order -> SettleEnum.Scene.REVERSE.codeEquals(order.getSettleScene())
                        && CommonEnum.YesOrNo.NO == order.getSettled())
                .findFirst()
                .orElse(null);
        stateVO.setReverseWaitSettleId(reverse == null ? null : reverse.getId());
        if (forward == null) {
            stateVO.setState(SettleEnum.State.NONE);
            stateVO.setRevocable(false);
            stateVO.setMessage("无待结算/结算记录");
            return stateVO;
        }
        if (CommonEnum.YesOrNo.YES == forward.getSettled()) {
            stateVO.setState(SettleEnum.State.SETTLED);
            stateVO.setSettleRecordId(forward.getSettleRecordId());
            stateVO.setRevocable(false);
            stateVO.setMessage("已生成结算单, 售后需生成次日反向结算单");
            return stateVO;
        }
        stateVO.setState(SettleEnum.State.WAIT_SETTLE);
        stateVO.setWaitSettleId(forward.getId());
        stateVO.setWaitSettleType(SettleEnum.ItemSource.GOODS.getCode());
        stateVO.setRevocable(false);
        stateVO.setMessage("待结算, 售后冲正抵减本单应结额");
        return stateVO;
    }

    /**
     * 按 SKU 定位其所属正向行
     *
     * <p>拆行后一订单有多行, 不能取"第一个正向行"了事 —— 该 SKU 可能属于另一个 SPU 行。</p>
     *
     * @param orders 该订单全部待结算行
     * @param skuId  SKU ID; null 时退化为取首个正向行
     * @return 正向行; 无则 null
     */
    private SettleOrder locateForwardRowBySku(List<SettleOrder> orders, Long skuId) {
        return orders.stream()
                .filter(order -> SettleEnum.Scene.FORWARD.codeEquals(order.getSettleScene()))
                .filter(order -> skuId == null || hasGoodsItemOfSku(order.getId(), skuId))
                .findFirst()
                .orElse(null);
    }

    /**
     * 判断待结算行是否含该 SKU 的商品明细
     *
     * @param settleOrderId 待结算行ID
     * @param skuId         SKU ID
     * @return 是否含该 SKU 商品明细
     */
    private boolean hasGoodsItemOfSku(Long settleOrderId, Long skuId) {
        return settleRepository.settleOrderItemList(settleOrderId).stream()
                .anyMatch(item -> SettleEnum.ItemSource.GOODS == item.getItemSource()
                        && skuId.equals(item.getSkuId()));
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
     * 回填建行所需快照: 订单主键、下单与支付时间、本行 SPU 审核通过时间
     *
     * <p>仅在快照列尚未落值时读源补齐; 已有值不覆盖, 保证节点重放幂等。
     * 查不到订单或商品时静默跳过, 不阻断结算主流程 —— 结算日推算自有回退分支。</p>
     *
     * @param settleOrder 待结算订单
     */
    private void fillOrderSnapshot(SettleOrder settleOrder) {
        if (settleOrder == null || StrUtil.isBlank(settleOrder.getOrderNo())) {
            return;
        }
        boolean orderSnapshotMissing = settleOrder.getOrderId() == null
                || settleOrder.getCreateOrderTime() == null || settleOrder.getPayTime() == null;
        if (orderSnapshotMissing) {
            OrderQuery query = new OrderQuery();
            query.setOrderNo(settleOrder.getOrderNo());
            OrderDTO order = orderRepository.order(query);
            if (order != null) {
                settleOrder.setOrderId(order.getId());
                settleOrder.setCreateOrderTime(order.getCreateTime());
                settleOrder.setPayTime(order.getPayTime());
            }
        }
        if (settleOrder.getSpuId() != null && settleOrder.getSpuAuditPassTime() == null) {
            settleOrder.setSpuAuditPassTime(querySpuAuditPassTime(settleOrder.getSpuId()));
        }
    }

    /**
     * 查 SPU 审核通过时间
     *
     * <p>经商品出站端口取数, 无渠道上下文故 accountId 传 null。查不到返回 null,
     * 由结算日推算回退 MONTH_ONLY。</p>
     *
     * @param spuId SPU ID
     * @return 审核通过时间; 无则 null
     */
    private LocalDateTime querySpuAuditPassTime(Long spuId) {
        List<ApiSpuVO> spuList = goodsApi.apiSpuVOList(List.of(spuId));
        if (ObjectUtils.isEmpty(spuList)) {
            return null;
        }
        // 先取行再取字段: 审核通过时间本身可为 null, 若先 map 再 findFirst 会踩 Optional.of(null) 的 NPE
        return spuList.stream()
                .filter(spu -> spuId.equals(spu.getId()))
                .findFirst()
                .map(ApiSpuVO::getAuditPassTime)
                .orElse(null);
    }

    /**
     * 计算到期时刻
     *
     * <p>收货即结=收货时刻; 完成即结=完成时刻; 完成后N天=完成时刻+N日; 其余节点尚未到期。
     * 到期时刻只是"最早可结的那一刻", 真正何时结算由 {@link #resolveSettleTime} 按账单周期推算。</p>
     *
     * @param command    节点入参
     * @param settleType 结算类型
     * @return 到期时刻; null=未到期 (不建结算日, 不参与 job)
     */
    private LocalDateTime resolveDueTime(SettleOrderNodeCommand command, Integer settleType) {
        LocalDateTime nodeTime = command.getNodeTime() == null ? LocalDateTime.now() : command.getNodeTime();
        if (SettleEnum.Node.RECEIVE == command.getNode()
                && SettleEnum.Type.RECEIVE.getCode().equals(settleType)) {
            return nodeTime;
        }
        if (SettleEnum.Node.COMPLETE != command.getNode()) {
            return null;
        }
        if (SettleEnum.Type.COMPLETE_DELAY.getCode().equals(settleType)) {
            Integer delayDay = resolveDelayDay(command.getSupplierId());
            return nodeTime.plusDays(delayDay == null || delayDay < 0 ? 0 : delayDay);
        }
        // 完成即结, 以及 RECEIVE 类型未在收货节点落库的补数据/重放: 一律以完成时刻兜底
        return nodeTime;
    }

    /**
     * 推算计划结算时刻 (本行何时结算)
     *
     * <p>结算日一经确定不再重算: 节点重放若按"当前时刻"重推周期, 会把已归档的行从一张结算单挪到另一张,
     * 破坏对账。故存量已有结算日时按其零点回 (存量只有日级精度)。</p>
     *
     * @param settleOrder 待结算订单
     * @param dueTime     到期时刻; null=未到期
     * @param supplierId  供应商ID (账期配置按其查)
     * @return 计划结算时刻; null=尚未到期, 不参与结算 job
     */
    private LocalDateTime resolveSettleTime(SettleOrder settleOrder, LocalDateTime dueTime, Long supplierId) {
        if (settleOrder.getSettleDate() != null) {
            return settleOrder.getSettleDate().atStartOfDay();
        }
        if (dueTime == null) {
            return null;
        }
        // 测试环境覆盖: 忽略供应商账期, 计划结算时刻 = 到期时刻 + 覆盖时长 (支持 时/分/天, 见 SettleCycleProperties)。
        // 生产不配该键即走下方真实账期推算。
        Duration override = SettleCycleProperties.overrideDuration();
        if (override != null) {
            return dueTime.plus(override);
        }
        LocalDate dueDate = dueTime.toLocalDate();
        SettlementConfigVO config = settleRepository.querySupplierSettlementConfig(supplierId);
        if (config != null && EarningsEnum.DataType.GOODS_AUDIT == config.getDataType()) {
            LocalDate goodsBill = resolveGoodsAuditBillDate(settleOrder, dueDate,
                    parseCycleInt(config.getDataTow(), "dataTow", supplierId));
            if (goodsBill != null) {
                return goodsBill.atStartOfDay();
            }
            // 审核时间缺失或周期非法 → 回退每月固定, 不中断结算
        }
        return resolveMonthlyBillDate(dueDate,
                parseCycleInt(config == null ? null : config.getDataOne(), "dataOne", supplierId)).atStartOfDay();
    }

    /**
     * MONTH_ONLY: 取到期后遇到的第一个"每月 N 日"
     *
     * @param dueDate 到期日
     * @param day     每月结算日; null 或越界由 {@link #monthlyBillDay} 兜底
     * @return 结算日
     */
    private LocalDate resolveMonthlyBillDate(LocalDate dueDate, Integer day) {
        LocalDate bill = dueDate.withDayOfMonth(monthlyBillDay(day));
        return dueDate.isAfter(bill) ? bill.plusMonths(1) : bill;
    }

    /**
     * GOODS_AUDIT: 以该 SPU 审核通过日为起点, 每 N 天一个结算日, 取不早于到期日的第一个
     *
     * <p>k 至少为 1: 避免"到期日恰好等于周期起点"导致当天到期当天结算、无对账窗口。</p>
     *
     * @param settleOrder 待结算订单 (取 spuId)
     * @param dueDate     到期日
     * @param cycleDay    周期天数 N
     * @return 结算日; 审核时间缺失或 N 非法时返回 null, 调用方回退 MONTH_ONLY
     */
    private LocalDate resolveGoodsAuditBillDate(SettleOrder settleOrder, LocalDate dueDate, Integer cycleDay) {
        if (cycleDay == null || cycleDay <= 0) {
            return null;
        }
        LocalDateTime auditPassTime = settleOrder.getSpuAuditPassTime();
        if (auditPassTime == null) {
            return null;
        }
        LocalDate start = auditPassTime.toLocalDate();
        if (!dueDate.isAfter(start)) {
            return start.plusDays(cycleDay);
        }
        long elapsed = ChronoUnit.DAYS.between(start, dueDate);
        long periods = Math.max(1, (elapsed + cycleDay - 1) / cycleDay);
        return start.plusDays(periods * cycleDay);
    }

    /**
     * 每月结算日合法化: 缺失回退 1 日, 越界钳到 {@link #MAX_MONTH_DAY}
     *
     * @param day 配置值
     * @return 1..MAX_MONTH_DAY 之间的日
     */
    private int monthlyBillDay(Integer day) {
        if (day == null || day < 1) {
            return DEFAULT_MONTH_DAY;
        }
        return Math.min(day, MAX_MONTH_DAY);
    }

    /**
     * 解析账期配置里的周期数字
     *
     * <p>{@code dataOne}/{@code dataTow} 在配置类里是 String, 脏值不得抛异常中断结算, 一律回退 null
     * 交由调用方走默认分支。</p>
     *
     * @param raw        配置原文
     * @param field      字段名 (仅用于日志定位)
     * @param supplierId 供应商ID (仅用于日志定位)
     * @return 解析出的整数; 空/非数字时 null
     */
    private Integer parseCycleInt(String raw, String field, Long supplierId) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        try {
            return Integer.valueOf(raw.trim());
        } catch (NumberFormatException e) {
            log.warn("供应商账期配置 {} 非数字, 走默认周期 supplierId={}, raw={}", field, supplierId, raw);
            return null;
        }
    }

    /**
     * 解析结算类型编码
     *
     * @param supplierId 供应商ID
     * @param explicit   显式传入类型
     * @param existType  存量快照类型
     * @return 结算类型编码 (0 完成即结 / 1 收货即结 / 2 完成后N天)
     */
    private Integer resolveSettleTypeCode(Long supplierId, SettleEnum.Type explicit, Integer existType) {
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
        return SettleEnum.Type.RECEIVE.getCode();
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
        Map<SettleEnum.ItemSource, List<SettleOrderItemCommand>> bySource = commands.stream()
                .collect(Collectors.groupingBy(SettleOrderItemCommand::getItemSource));
        for (Map.Entry<SettleEnum.ItemSource, List<SettleOrderItemCommand>> entry : bySource.entrySet()) {
            SettleEnum.ItemSource source = entry.getKey();
            boolean goodsBySku = SettleEnum.ItemSource.GOODS == source
                    && entry.getValue().stream().allMatch(item -> item.getSkuId() != null);
            if (goodsBySku) {
                // 商品明细按 SKU 增量替换: 拆单发货/分批收货完成时, 后一批不能覆盖前一批 SKU 明细
                entry.getValue().stream().map(SettleOrderItemCommand::getSkuId).distinct()
                        .forEach(skuId -> settleRepository.settleOrderItemDeleteBySku(settleOrder.getId(), skuId));
            } else {
                // 按 (来源, 售后单, SKU) 精确替换: 同一售后单含同 SPU 多个 SKU 时, 后一 SKU 不得删掉前一 SKU 的明细;
                // skuId 为空 (正向整单运费行) 仍按来源整体替换, 与原行为一致
                for (SettleOrderItemCommand cmd : entry.getValue()) {
                    settleRepository.settleOrderItemDeleteBySource(settleOrder.getId(), source,
                            cmd.getRefundId(), cmd.getSkuId());
                }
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
                item.setItemSource(source);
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
     * @param supplierId     供应商ID
     * @param settleDate     归属结算日
     * @param recordType     结算单类型
     * @param planSettleTime 计划结算时刻 (建单时落 settle_time); null 回退账单日零点
     * @return 结算单 DTO
     */
    private SettleRecordDTO ensureSettleRecord(Long supplierId, LocalDate settleDate, SettleEnum.RecordType recordType,
                                               LocalDateTime planSettleTime) {
        SettleRecordDTO exist = settleRepository.settleRecordBySupplierAndDate(supplierId, settleDate, recordType);
        if (exist != null) {
            return exist;
        }
        return createEmptyRecordDTO(supplierId, settleDate, recordType, planSettleTime);
    }

    /**
     * 重构结算单: 单头金额 + 类型×SPU 明细 (由待结算订单与订单明细重算)
     *
     * <p>不动 settle_time: 该列承载"计划结算时刻 → 实际结算时刻", 由建单与结算执行两处写,
     * 重算金额时覆盖会把已结算单的实际时刻改回计划值。</p>
     *
     * @param settleRecord 结算单
     * @param supplierId   供应商ID
     * @param settleDate   归属结算日
     * @param scene        结算场景
     */
    private void rebuildSettleRecord(SettleRecordDTO settleRecord, Long supplierId, LocalDate settleDate,
                                     SettleEnum.Scene scene) {
        List<SettleOrder> orders = settleRepository.settleOrderListBySupplierDate(supplierId, settleDate, scene);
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
            if (reverseOfRecordId == null && SettleEnum.Scene.REVERSE == scene) {
                reverseOfRecordId = order.getSourceSettleRecordId();
            }
            for (SettleOrderItem item : settleRepository.settleOrderItemList(order.getId())) {
                String key = item.getItemSource().getCode() + "#" + item.getSpuId();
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
        settleRecord.setGoodsAmount(goodsAmount);
        settleRecord.setFreightAmount(freightAmount);
        settleRecord.setRefundAmount(refundAmount);
        settleRecord.setSettleMoney(settleMoney);
        settleRecord.setSettleGoodsNum(goodsNum);
        if (settleRecord.getCode() == null) {
            settleRecord.setCode(generateSettleRecordCode());
        }
        if (SettleEnum.Scene.REVERSE == scene && reverseOfRecordId != null) {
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
     * 校验反向结算入参
     *
     * @param command 反向结算入参
     */
    private void checkReverseSettleCommand(ReverseSettleCommand command) {
        ThrowsException.isTrue(command == null || StrUtil.isBlank(command.getOrderNo()), BaseErrorCode.PARAM, "交易单号不能为空");
        ThrowsException.isTrue(command.getSupplierId() == null || command.getRefundId() == null, BaseErrorCode.PARAM, "供应商/售后单不能为空");
        ThrowsException.isTrue(command.getReverseAmount() == null || command.getReverseAmount().isNull() || !command.getReverseAmount().greaterThanZero(), BaseErrorCode.PARAM, "冲正金额必须大于 0");
    }
}
