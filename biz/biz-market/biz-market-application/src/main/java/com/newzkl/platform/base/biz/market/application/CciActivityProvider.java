package com.newzkl.platform.base.biz.market.application;

import com.newzkl.platform.base.biz.market.domain.cci.service.CciActivityDomain;
import com.newzkl.platform.base.biz.market.facade.CciActivityFacade;
import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderCheckRpcQuery;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityAggregateDTO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityDTO;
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
