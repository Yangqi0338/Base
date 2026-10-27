package com.newzkl.platform.base.biz.user.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreChannelRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.biz.user.domain.adapt.api.StoreBriefApi;
import com.newzkl.platform.base.biz.user.domain.adapt.api.StoreBriefVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@link StoreBriefApi} 默认兜底实现
 *
 * @author KC
 */
@Slf4j
@Component
public class StoreBriefApiImpl implements StoreBriefApi {

    @RpcReference
    private StoreFacade storeFacade;

    @Override
    public StoreBriefVO storeByChannelId(Long channelId) {
        if (channelId == null) {
            return null;
        }
        StoreInfoRpcVO rpcVO = storeFacade.storeByChannelId(StoreChannelRpcQuery.of(channelId));
        if (rpcVO == null) {
            return null;
        }
        StoreBriefVO vo = new StoreBriefVO();
        vo.setId(rpcVO.getId());
        vo.setName(rpcVO.getName());
        vo.setLogo(rpcVO.getLogo());
        return vo;
    }
}