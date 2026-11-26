package com.newzkl.platform.base.biz.market.application;

import com.newzkl.platform.base.biz.market.application.service.CciActivityGoodsService;
import com.newzkl.platform.base.biz.market.domain.cci.service.CciActivityDomain;
import com.newzkl.platform.base.biz.market.facade.CciActivityFacade;
import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderCheckRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciSelfAwardRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciSelfAwardRpcVO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityAggregateDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciAwardAmountDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciRefundFlags;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * CCI 分销活动对外契约实现（inbound provider）
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class CciActivityProvider implements CciActivityFacade {

    private final CciActivityDomain cciActivityDomain;
    private final CciActivityGoodsService cciActivityGoodsService;

    @Override
    public CciActivitySnapshotRpcVO checkAndSnapshot(CciOrderCheckRpcQuery query) {
        CciActivitySnapshotRpcVO vo = new CciActivitySnapshotRpcVO();
        vo.setUsable(false);
        CciActivityAggregateDTO aggregate = cciActivityDomain.detailAggregate(query.getActivityId());
        if (!cciActivityDomain.usableAt(aggregate, LocalDateTime.now())) {
            return vo;
        }
        CciActivityDTO activity = aggregate.getActivity();
        vo.setUsable(true);
        vo.setActivityId(activity.getId());
        vo.setActivityNo(activity.getActivityNo());
        vo.setActivityName(activity.getName());
        vo.setSettleNode(activity.getSettleNode());
        vo.setRefundLimitList(fillRefundLimit(activity.getRefundFlags()));
        vo.setValidSpuIds(intersectValidSpuIds(query.getSpuIds(), cciActivityDomain.validSpuIds(activity.getId())));
        return vo;
    }

    @Override
    public CciSelfAwardRpcVO selfAward(CciSelfAwardRpcQuery query) {
        CciSelfAwardRpcVO vo = new CciSelfAwardRpcVO();
        vo.setUsable(false);
        // 活动不可用不展示奖励 (对齐活动专区商品卡整组剔除语义)
        if (!cciActivityDomain.checkActivityUsable(query.getActivityId())) {
            return vo;
        }
        // 商品不在活动有效商品集内不展示奖励
        if (!cciActivityDomain.validSpuIds(query.getActivityId()).contains(query.getSpuId())) {
            return vo;
        }
        // 计算口径与活动专区商品卡单一权威一致, 无第一代配置留空
        CciAwardAmountDTO amounts = cciActivityGoodsService.selfAwardAmounts(query.getActivityId(), query.getSellPrice());
        if (amounts == null) {
            return vo;
        }
        vo.setUsable(true);
        vo.setCciAmount(amounts.getCciAmount());
        vo.setCommissionAmount(amounts.getCommissionAmount());
        return vo;
    }

    /**
     * 转换售后/取消限制为限制项集合
     *
     * @param flags 活动售后限制配置, 空配置视为无限制
     * @return 限制项集合, 永不为 null
     */
    private List<CciActivityEnum.RefundFlag> fillRefundLimit(CciRefundFlags flags) {
        if (flags == null) {
            return List.of();
        }
        return flags.toFlagList();
    }

    /**
     * 入参 SPU 集与活动有效商品集取交集, 保持入参顺序
     *
     * @param querySpuIds 订单商品 SPU 集
     * @param validSpuIds 活动有效商品 SPU 集
     * @return 交集
     */
    private List<Long> intersectValidSpuIds(List<Long> querySpuIds, List<Long> validSpuIds) {
        if (querySpuIds == null || querySpuIds.isEmpty() || validSpuIds.isEmpty()) {
            return List.of();
        }
        Set<Long> validSet = new HashSet<>(validSpuIds);
        return querySpuIds.stream().filter(validSet::contains).distinct().toList();
    }
}
