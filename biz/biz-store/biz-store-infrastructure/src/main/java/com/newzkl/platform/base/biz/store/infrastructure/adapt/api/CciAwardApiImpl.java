package com.newzkl.platform.base.biz.store.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.market.facade.CciActivityFacade;
import com.newzkl.platform.base.biz.market.facade.model.CciSelfAwardRpcQuery;
import com.newzkl.platform.base.biz.market.facade.model.CciSelfAwardRpcVO;
import com.newzkl.platform.base.biz.store.domain.adapt.api.CciAwardApi;
import com.newzkl.platform.base.biz.store.model.vo.CciAwardVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * CCI 活动奖励跨域适配
 *
 * <p>活动插件缺席 (facade null) 时静默降级为不可用, 展示侧无 CCI 角标, 不抛异常</p>
 *
 * @author noah
 */
@Slf4j
@Component
public class CciAwardApiImpl implements CciAwardApi {

    @RpcReference
    private CciActivityFacade facade;

    @Override
    public CciAwardVO cciAward(Long activityId, Long spuId, Money sellPrice) {
        if (facade == null) {
            log.warn("CCI 活动插件缺席, 奖励展示降级为不可用, activityId={}", activityId);
            CciAwardVO empty = new CciAwardVO();
            empty.setUsable(false);
            return empty;
        }
        CciSelfAwardRpcQuery query = new CciSelfAwardRpcQuery();
        query.setActivityId(activityId);
        query.setSpuId(spuId);
        query.setSellPrice(sellPrice);
        CciSelfAwardRpcVO rpcVO = facade.selfAward(query);
        if (rpcVO == null) {
            CciAwardVO empty = new CciAwardVO();
            empty.setUsable(false);
            return empty;
        }
        return TransferUtils.transfer(rpcVO, CciAwardVO::new);
    }
}
