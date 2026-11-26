package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.market.facade.CciActivityFacade;
import com.newzkl.platform.base.biz.market.facade.CciCommissionFacade;
import com.newzkl.platform.base.biz.market.facade.model.CciActivitySnapshotRpcVO;
import com.newzkl.platform.base.biz.market.facade.model.CciCommissionGrantRpcReq;
import com.newzkl.platform.base.biz.market.facade.model.CciOrderCheckRpcQuery;
import com.newzkl.platform.base.biz.order.domain.adapt.api.CciActivityApi;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckQuery;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciActivityCheckRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * CCI 分销活动出站端口实现
 *
 * <p>经市场域 {@link CciActivityFacade}(市场域 application 实现) 校验活动并拍快照。Base 单体现态下 facade 实现与本类同上下文,
 * 直接按接口注入; 拆服务时改为远程 consumer, 端口签名不变</p>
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
        CciOrderCheckRpcQuery rpcQuery = new CciOrderCheckRpcQuery();
        rpcQuery.setActivityId(query.getActivityId());
        rpcQuery.setGoodsIds(query.getStoreGoodsIdList());
        CciActivitySnapshotRpcVO snapshot = cciActivityFacade.checkAndSnapshot(rpcQuery);
        if (snapshot == null) {
            CciActivityCheckRes miss = new CciActivityCheckRes();
            miss.setUsable(false);
            return miss;
        }
        CciActivityCheckRes res = TransferUtils.transfer(snapshot, CciActivityCheckRes::new);
        res.setValidStoreGoodsIds(snapshot.getValidGoodsIds() == null ? List.of() : snapshot.getValidGoodsIds());
        return res;
    }

    @Override
    public int grantCommissions(Long orderId) {
        return cciCommissionFacade.grantCommissions(CciCommissionGrantRpcReq.of(orderId));
    }
}
