package com.newzkl.platform.base.biz.order.infrastructure.adapt.repository.settle;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.infrastructure.dao.settle.SettleOrderDAO;
import com.newzkl.platform.base.biz.order.infrastructure.dao.settle.SettleRecordDAO;
import com.newzkl.platform.base.biz.order.infrastructure.dao.settle.SettleRecordItemDAO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.SettleOrderDO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.SettleRecordDO;
import com.newzkl.platform.base.biz.order.infrastructure.entity.SettleRecordItemDO;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrder;
import com.newzkl.platform.base.biz.order.model.dto.SettleOrderItem;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordDTO;
import com.newzkl.platform.base.biz.order.model.dto.SettleRecordItemDTO;
import com.newzkl.platform.base.biz.order.model.req.SettleTypeListReq;
import com.newzkl.platform.base.biz.order.model.req.query.SettleOrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordItemQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordQuery;
import com.newzkl.platform.base.biz.order.model.vo.SettleOrderWaitVO;
import com.newzkl.platform.base.biz.order.model.vo.SettleRecordVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigOutVO;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 结算仓储实现 (9402: 结算单 + 待结算订单 + 订单明细)
 *
 * @author KC
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class SettleRepositoryImpl extends RepositorySupport implements SettleRepository {

    private final SettleOrderDAO settleOrderDAO;
    private final SettleRecordDAO settleRecordDAO;
    private final SettleRecordItemDAO settleRecordItemDAO;
    private final SupplierApi supplierFacade;

    // ==================== settle_record ====================

    @Override
    public SettleRecordVO settleRecordVO(Long settleRecordId) {
        SettleRecordDO settleRecordDO = settleRecordDAO.selectById(settleRecordId);
        return settleRecordDO == null ? null : TransferUtils.transfer(settleRecordDO, SettleRecordVO.class);
    }

    @Override
    public SettleRecordDTO settleRecordBySupplierAndDate(Long supplierId, LocalDate settleDate, SettleEnum.RecordType recordType) {
        SettleRecordDO settleRecordDO = settleRecordDAO.selectOne(new LambdaQueryWrapper<SettleRecordDO>()
                .eq(SettleRecordDO::getSupplierId, supplierId)
                .eq(SettleRecordDO::getSettleDate, settleDate)
                .eq(SettleRecordDO::getRecordType, recordType)
                .last("limit 1"), false);
        return settleRecordDO == null ? null : TransferUtils.transfer(settleRecordDO, SettleRecordDTO.class);
    }

    @Override
    public List<SettleRecordDTO> settleRecordListByDate(LocalDate settleDate, SettleEnum.RecordType recordType) {
        List<SettleRecordDO> list = settleRecordDAO.selectList(new LambdaQueryWrapper<SettleRecordDO>()
                .eq(SettleRecordDO::getSettleDate, settleDate)
                .eq(recordType != null, SettleRecordDO::getRecordType, recordType));
        return TransferUtils.transfers(list, SettleRecordDTO.class);
    }

    @Override
    public Page<SettleRecordVO> settleRecordVOList(SettleRecordQuery query) {
        Page<SettleRecordDO> page = settleRecordDAO.selectPage(RepositorySupport.page(query), settleRecordDAO.getLw(query));
        return TransferUtils.transferPage(page, SettleRecordVO.class);
    }

    @Override
    public Page<SettleRecordItemDTO> settleRecordItemPage(SettleRecordItemQuery query) {
        Page<SettleRecordItemDO> page = settleRecordItemDAO.selectPage(RepositorySupport.page(query), settleRecordItemDAO.getLw(query));
        return TransferUtils.transferPage(page, SettleRecordItemDTO.class);
    }

    @Override
    public void settleRecordSave(SettleRecordDTO settleRecord) {
        if (settleRecord.getId() == null) {
            settleRecord.setId(SnowflakeGenerator.getSnowflakeId());
        }
        settleRecordDAO.insert(TransferUtils.transfer(settleRecord, SettleRecordDO.class));
    }

    @Override
    public int settleRecordMarkSettled(Long settleRecordId, LocalDateTime settleTime) {
        if (settleRecordId == null) {
            return 0;
        }
        // CAS: 仅未结算单可标记, 命中 0 行说明并发下已被他人结算, 调用方不得再打款/发消息;
        // 命中即把 settle_time 由"计划结算时刻"覆盖为实际结算时刻
        return settleRecordDAO.update(null, new LambdaUpdateWrapper<SettleRecordDO>()
                .eq(SettleRecordDO::getId, settleRecordId)
                .eq(SettleRecordDO::getSettled, CommonEnum.YesOrNo.NO)
                .set(SettleRecordDO::getSettled, CommonEnum.YesOrNo.YES)
                .set(SettleRecordDO::getSettleTime, settleTime));
    }

    @Override
    public void settleRecordEdit(SettleRecordDTO settleRecord) {
        settleRecordDAO.updateById(TransferUtils.transfer(settleRecord, SettleRecordDO.class));
    }

    @Override
    public void settleRecordItemDeleteByRecordId(Long settleRecordId) {
        if (settleRecordId == null) {
            return;
        }
        settleRecordItemDAO.delete(new LambdaQueryWrapper<SettleRecordItemDO>()
                .eq(SettleRecordItemDO::getSettleRecordId, settleRecordId));
    }

    @Override
    public void settleRecordItemSaveBatch(List<SettleRecordItemDTO> settleRecordItemList) {
        if (ObjectUtil.isEmpty(settleRecordItemList)) {
            return;
        }
        for (SettleRecordItemDTO item : settleRecordItemList) {
            if (item.getId() == null) {
                item.setId(SnowflakeGenerator.getSnowflakeId());
            }
        }
        settleRecordItemDAO.insert(TransferUtils.transfers(settleRecordItemList, SettleRecordItemDO.class));
    }

    // ==================== settle_order ====================

    @Override
    public SettleOrder settleOrderBySupplierSpu(String orderNo, Long supplierId, Long spuId, SettleEnum.Scene scene, Long reverseRef) {
        SettleOrderDO settleOrderDO = settleOrderDAO.selectOne(
                settleOrderDAO.getLwBySupplierSpu(orderNo, supplierId, spuId, scene.getCode(), reverseRef).last("limit 1"), false);
        if (settleOrderDO != null) {
            return TransferUtils.transfer(settleOrderDO, SettleOrder.class);
        }
        if (spuId == null) {
            return null;
        }
        // 新旧双模: 精确 SPU 行不存在时复用该订单该供应商的存量旧行 (spu_id 为空), 避免重复建一行
        SettleOrderDO legacy = settleOrderDAO.selectOne(
                settleOrderDAO.getLwBySupplierSpu(orderNo, supplierId, null, scene.getCode(), reverseRef).last("limit 1"), false);
        return legacy == null ? null : TransferUtils.transfer(legacy, SettleOrder.class);
    }

    @Override
    public List<SettleOrder> settleOrderList(SettleOrderQuery query) {
        return TransferUtils.transfers(settleOrderDAO.selectList(settleOrderDAO.getLw(query)), SettleOrder.class);
    }

    @Override
    public List<SettleOrder> settleOrderListBySupplierDate(Long supplierId, LocalDate settleDate, SettleEnum.Scene scene) {
        List<SettleOrderDO> list = settleOrderDAO.selectList(new LambdaQueryWrapper<SettleOrderDO>()
                .eq(SettleOrderDO::getSupplierId, supplierId)
                .eq(SettleOrderDO::getSettleDate, settleDate)
                .eq(SettleOrderDO::getSettleScene, scene.getCode()));
        return TransferUtils.transfers(list, SettleOrder.class);
    }

    @Override
    public List<SettleOrder> settleOrderListByOrderNo(String orderNo) {
        return TransferUtils.transfers(settleOrderDAO.selectList(new LambdaQueryWrapper<SettleOrderDO>()
                .eq(SettleOrderDO::getOrderNo, orderNo)), SettleOrder.class);
    }

    @Override
    public Long settleOrderSave(SettleOrder settleOrder) {
        SettleOrderDO settleOrderDO = TransferUtils.transfer(settleOrder, SettleOrderDO.class);
        if (settleOrderDO.getId() == null) {
            settleOrderDO.setId(SnowflakeGenerator.getSnowflakeId());
            settleOrderDAO.insert(settleOrderDO);
        } else {
            settleOrderDAO.updateById(settleOrderDO);
        }
        return settleOrderDO.getId();
    }

    @Override
    public int settleOrderEditSettleDate(Long settleOrderId, LocalDate settleDate, Integer settleType, Integer triggerNode) {
        if (settleOrderId == null) {
            return 0;
        }
        return settleOrderDAO.update(null, new LambdaUpdateWrapper<SettleOrderDO>()
                .eq(SettleOrderDO::getId, settleOrderId)
                .set(SettleOrderDO::getSettleDate, settleDate)
                .set(SettleOrderDO::getSettleType, settleType)
                .set(SettleOrderDO::getTriggerNode, triggerNode));
    }

    @Override
    public int settleOrderMarkSettled(List<Long> settleOrderIdList, Long settleRecordId, LocalDateTime settleTime) {
        if (ObjectUtil.isEmpty(settleOrderIdList)) {
            return 0;
        }
        // CAS: 仅未结算行可标记, 命中 0 行说明并发下已被他人结算
        return settleOrderDAO.update(null, new LambdaUpdateWrapper<SettleOrderDO>()
                .in(SettleOrderDO::getId, settleOrderIdList)
                .eq(SettleOrderDO::getSettled, CommonEnum.YesOrNo.NO)
                .set(SettleOrderDO::getSettled, CommonEnum.YesOrNo.YES)
                .set(SettleOrderDO::getSettleRecordId, settleRecordId)
                .set(SettleOrderDO::getSettleTime, settleTime));
    }

    @Override
    public int settleOrderEditRecordId(List<Long> settleOrderIdList, Long settleRecordId) {
        if (ObjectUtil.isEmpty(settleOrderIdList) || settleRecordId == null) {
            return 0;
        }
        return settleOrderDAO.update(null, new LambdaUpdateWrapper<SettleOrderDO>()
                .in(SettleOrderDO::getId, settleOrderIdList)
                .set(SettleOrderDO::getSettleRecordId, settleRecordId));
    }

    @Override
    public void settleOrderItemSaveBatch(List<SettleOrderItem> settleOrderItemList) {
        if (ObjectUtil.isEmpty(settleOrderItemList)) {
            return;
        }
        Map<Long, List<SettleOrderItem>> byOrderId = new HashMap<>();
        for (SettleOrderItem item : settleOrderItemList) {
            if (item.getId() == null) {
                item.setId(SnowflakeGenerator.getSnowflakeId());
            }
            byOrderId.computeIfAbsent(item.getSettleOrderId(), k -> new ArrayList<>()).add(item);
        }
        byOrderId.forEach((settleOrderId, items) -> {
            SettleOrderDO orderDO = settleOrderDAO.selectById(settleOrderId);
            if (orderDO == null) {
                return;
            }
            List<SettleOrderItem> merged = orderDO.getSettleOrderItem() == null
                    ? new ArrayList<>() : new ArrayList<>(orderDO.getSettleOrderItem());
            for (SettleOrderItem item : items) {
                merged.removeIf(exist -> sameItem(exist, item));
                merged.add(item);
            }
            orderDO.setSettleOrderItem(merged);
            settleOrderDAO.updateById(orderDO);
        });
    }

    @Override
    public List<SettleOrderItem> settleOrderItemList(Long settleOrderId) {
        SettleOrderDO orderDO = settleOrderDAO.selectById(settleOrderId);
        return orderDO == null || orderDO.getSettleOrderItem() == null
                ? new ArrayList<>() : orderDO.getSettleOrderItem();
    }

    @Override
    public List<SettleOrderItem> settleOrderItemListByOrderSku(String orderNo, Long skuId) {
        List<SettleOrderDO> orderDOList = settleOrderDAO.selectList(new LambdaQueryWrapper<SettleOrderDO>()
                .eq(SettleOrderDO::getOrderNo, orderNo));
        List<SettleOrderItem> result = new ArrayList<>();
        for (SettleOrderDO orderDO : orderDOList) {
            if (orderDO.getSettleOrderItem() == null) {
                continue;
            }
            orderDO.getSettleOrderItem().stream()
                    .filter(item -> skuId == null || skuId.equals(item.getSkuId()))
                    .forEach(result::add);
        }
        return result;
    }

    @Override
    public List<SettleOrderWaitVO> settleTypeList(SettleTypeListReq req) {
        // 快速返回: 结算单或类型缺失时无行可查, 与旧接口一致回空列表
        if (req == null || req.getSettleRecordId() == null || req.getType() == null) {
            return new ArrayList<>();
        }

        // 复用待结算订单查询: settleRecordId 条件已在 DAO getLw 增强, 一次取回该结算单的正反向行
        SettleOrderQuery query = new SettleOrderQuery();
        query.setSettleRecordId(req.getSettleRecordId());
        List<SettleOrder> settleOrderList = settleOrderList(query);
        // 单头的结算时间: 未结算的单是"计划结算时刻", 供明细行在结算前也能展示结算时间
        SettleRecordVO settleRecord = settleRecordVO(req.getSettleRecordId());
        LocalDateTime planSettleTime = settleRecord == null ? null : settleRecord.getSettleTime();

        List<SettleOrderWaitVO> result = new ArrayList<>();
        for (SettleOrder settleOrder : settleOrderList) {
            // 历史行可能未写行内 JSON 明细, 直接跳过
            if (settleOrder.getSettleOrderItem() == null) {
                continue;
            }

            for (SettleOrderItem item : settleOrder.getSettleOrderItem()) {
                // 一张结算单混有商品/运费/冲正明细, 按入参类型逐行过滤
                if (!req.getType().equals(item.getItemSource())) {
                    continue;
                }
                result.add(toSettleOrderWaitVO(settleOrder, item, req.getType(), planSettleTime));
            }
        }
        return result;
    }

    /**
     * 待结算订单行 + 行内 JSON 明细 → 结算类型明细出参
     *
     * <p>订单级状态/时间与订单快照取 settle_order, 商品快照取 JSON 明细, 读路径不访问 order / sku_order。</p>
     *
     * @param settleOrder     待结算订单行
     * @param item            行内 JSON 明细
     * @param type            明细类型编码 (见 {@link SettleEnum.ItemSource})
     * @param planSettleTime  所属结算单的计划结算时刻; 未结算行展示, 已结算行用行级实际时刻
     * @return 结算类型明细出参
     */
    private SettleOrderWaitVO toSettleOrderWaitVO(SettleOrder settleOrder, SettleOrderItem item, Integer type,
                                                  LocalDateTime planSettleTime) {
        SettleOrderWaitVO vo = new SettleOrderWaitVO();
        vo.setId(item.getId());
        vo.setSupplierId(settleOrder.getSupplierId());
        vo.setOrderNo(settleOrder.getOrderNo());
        vo.setOrderId(settleOrder.getOrderId());
        vo.setSkuOrderId(item.getSkuOrderId());
        vo.setType(item.getItemSource());

        // 金额按明细类型取对应列: 货款 / 运费 / 冲正额(正数)
        SettleEnum.ItemSource source = SettleEnum.ItemSource.getByCode(type);
        Money amount = switch (source == null ? SettleEnum.ItemSource.GOODS : source) {
            case FREIGHT -> item.getFreightAmount();
            case REVERSE -> item.getRefundAmount();
            default -> item.getGoodsAmount();
        };
        // Money.NULL 哨兵按"无值"回 null, 不能落 0
        vo.setOrderMoney(Money.isNull(amount) ? null : amount);

        vo.setSpuId(item.getSpuId());
        vo.setSkuId(item.getSkuId());
        vo.setSkuCount(item.getSkuCount());
        // 出参沿用旧契约的数字码: 二态 NO=0 / YES=1
        vo.setSettleState(settleOrder.getSettled() == null ? null : settleOrder.getSettled().getCode());
        // 结算时间: 已结算行取行级实际时刻, 未结算行取所属结算单的计划结算时刻 (含时分秒)
        vo.setSettleTime(CommonEnum.YesOrNo.YES == settleOrder.getSettled() ? settleOrder.getSettleTime() : planSettleTime);
        vo.setSpuImg(item.getSpuImg());
        vo.setSpuName(item.getSpuName());
        // skuName 承载规格属性 JSON, 前端 toSkuText 解析
        vo.setSkuName(item.getSkuAttr());
        vo.setRefundState(settleOrder.getRefundState() == null ? null : settleOrder.getRefundState().getCode());
        // 非冲正行 refundId 写入 0, 出参按"无售后"回 null
        vo.setRefundId(item.getRefundId() == null || item.getRefundId() == 0L ? null : item.getRefundId());
        vo.setCreateOrderTime(settleOrder.getCreateOrderTime());
        return vo;
    }

    @Override
    public int settleOrderItemDeleteBySku(Long settleOrderId, Long skuId) {
        SettleOrderDO orderDO = settleOrderDAO.selectById(settleOrderId);
        if (orderDO == null || orderDO.getSettleOrderItem() == null) {
            return 0;
        }
        List<SettleOrderItem> remain = new ArrayList<>(orderDO.getSettleOrderItem());
        int before = remain.size();
        remain.removeIf(item -> skuId.equals(item.getSkuId())
                && SettleEnum.ItemSource.GOODS.codeEquals(item.getItemSource()));
        if (before == remain.size()) {
            return 0;
        }
        orderDO.setSettleOrderItem(remain);
        settleOrderDAO.updateById(orderDO);
        return before - remain.size();
    }

    @Override
    public int settleOrderItemDeleteBySource(Long settleOrderId, SettleEnum.ItemSource itemSource, Long refundId, Long skuId) {
        SettleOrderDO orderDO = settleOrderDAO.selectById(settleOrderId);
        if (orderDO == null || orderDO.getSettleOrderItem() == null) {
            return 0;
        }
        List<SettleOrderItem> remain = new ArrayList<>(orderDO.getSettleOrderItem());
        int before = remain.size();
        remain.removeIf(item -> itemSource.codeEquals(item.getItemSource())
                && (refundId == null || refundId.equals(item.getRefundId()))
                && (skuId == null || skuId.equals(item.getSkuId())));
        if (before == remain.size()) {
            return 0;
        }
        orderDO.setSettleOrderItem(remain);
        settleOrderDAO.updateById(orderDO);
        return before - remain.size();
    }

    /**
     * 判断两条明细是否为同一行
     *
     * <p>优先按主键; 无主键时按 (来源, SKU 订单, 售后单) 组合, 与旧表唯一键一致。</p>
     */
    private boolean sameItem(SettleOrderItem left, SettleOrderItem right) {
        if (left.getId() != null && right.getId() != null) {
            return left.getId().equals(right.getId());
        }
        return Objects.equals(left.getItemSource(), right.getItemSource())
                && Objects.equals(left.getSkuOrderId(), right.getSkuOrderId())
                && Objects.equals(left.getRefundId(), right.getRefundId());
    }

    @Override
    public SettlementConfigVO querySupplierSettlementConfig(Long supplierId) {
        SettlementConfigOutVO config = CollUtil.getFirst(supplierFacade.settlementConfigBatch(CollUtil.newArrayList(supplierId)));
        return config == null ? null : config.getConfig();
    }
}
