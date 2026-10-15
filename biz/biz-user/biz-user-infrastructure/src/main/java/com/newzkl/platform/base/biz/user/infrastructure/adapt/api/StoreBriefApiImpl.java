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
 * {@link StoreBriefApi} 的跨域实现
 *
 * <p>经 {@code StoreFacade} 调 biz-store 的门店能力。Base 当前为单体, facade 实现
 * 与本类同上下文, 直接按接口注入即可; 将来拆服务时改为远程 consumer, 本类与领域层零改动。</p>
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