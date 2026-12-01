package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.market.facade.CciActivityFacade;
import com.newzkl.platform.base.biz.market.facade.CciCommissionFacade;
import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionGrantRpcReq;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderActivityBindRpcReq;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderActivityRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderActivityRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderCheckRpcQuery;
import com.newzkl.platform.base.biz.order.domain.adapt.api.CciActivityApi;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckQuery;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckRes;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciOrderActivityBindDTO;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciOrderActivityDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * CCI 分销活动出站端口实现
 *
 * <p>经市场域 {@link CciActivityFacade}(活动插件 plugin-activity 的 provider 实现) 校验活动/绑定关联数据/守卫读源。
 * facade 经 {@code @RpcReference}(required=false) 注入, 活动插件未装配时字段为 null,
 * 各方法按"无活动"静默降级 (校验→不可用/发放→0/绑定→no-op/读取→空集), 订单链路自洽运行</p>
 *
 * @author noah
 */
@Slf4j
@Component("orderCciActivityApi")
public class CciActivityApiImpl implements CciActivityApi {

    @RpcReference
    private CciActivityFacade cciActivityFacade;

    @RpcReference
    private CciCommissionFacade cciCommissionFacade;

    @Override
    public CciActivityCheckRes checkAndSnapshot(CciActivityCheckQuery query) {
        if (cciActivityFacade == null) {
            log.warn("[order][cci] 活动插件未装配, 下单校验降级为不可用, activityId={}", query == null ? null : query.getActivityId());
            CciActivityCheckRes miss = new CciActivityCheckRes();
            miss.setUsable(false);
            return miss;
        }
        CciOrderCheckRpcQuery rpcQuery = new CciOrderCheckRpcQuery();
        rpcQuery.setActivityId(query.getActivityId());
        rpcQuery.setGoodsIds(query.getGoodsIdList());
        CciActivitySnapshotRpcVO snapshot = cciActivityFacade.checkAndSnapshot(rpcQuery);
        if (snapshot == null) {
            CciActivityCheckRes miss = new CciActivityCheckRes();
            miss.setUsable(false);
            return miss;
        }
        CciActivityCheckRes res = TransferUtils.transfer(snapshot, CciActivityCheckRes::new);
        res.setValidGoodsIds(snapshot.getValidGoodsIds() == null ? List.of() : snapshot.getValidGoodsIds());
        return res;
    }

    @Override
    public int grantCommissions(Long orderId) {
        if (cciCommissionFacade == null) {
            log.warn("[order][cci] 分佣插件未装配, 分佣发放降级为 0, orderId={}", orderId);
            return 0;
        }
        return cciCommissionFacade.grantCommissions(CciCommissionGrantRpcReq.of(orderId));
    }

    @Override
    public void bindOrderActivity(CciOrderActivityBindDTO dto) {
        if (cciActivityFacade == null) {
            log.warn("[order][cci] 活动插件未装配, 关联数据绑定降级为 no-op, orderId={}", dto == null ? null : dto.getOrderId());
            return;
        }
        cciActivityFacade.bindOrderActivity(TransferUtils.transfer(dto, CciOrderActivityBindRpcReq.class));
    }

    @Override
    public List<CciOrderActivityDTO> listOrderActivity(List<Long> orderIds) {
        if (cciActivityFacade == null) {
            log.warn("[order][cci] 活动插件未装配, 关联数据读取降级为空集, orderIds={}", orderIds);
            return Collections.emptyList();
        }
        if (orderIds == null || orderIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<CciOrderActivityRpcVO> records = cciActivityFacade.listOrderActivity(CciOrderActivityRpcQuery.of(orderIds));
        return records == null ? Collections.emptyList() : TransferUtils.transfers(records, CciOrderActivityDTO.class);
    }
}
