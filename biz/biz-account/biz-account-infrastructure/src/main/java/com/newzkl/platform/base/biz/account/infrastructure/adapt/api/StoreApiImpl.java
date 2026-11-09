package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreBriefVO;
import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreBatchRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.biz.store.facade.model.StoreRegisterReq;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Service;

import java.util.List;

@Service("accountStoreApi")
public class StoreApiImpl implements StoreApi {

    @RpcReference
    private StoreFacade storeFacade;

    @Override
    public boolean openStore(Long accountId, Long storeType, String storeName, String address) {
        StoreRegisterReq req = new StoreRegisterReq();
        req.setChannelId(accountId);
        req.setStoreType(storeType);
        req.setStoreName(storeName);
        req.setAddress(address);
        return storeFacade.openStore(req);
    }

    @Override
    public StoreBriefVO storeBriefByChannelId(Long channelId) {
        if (channelId == null) {
            return null;
        }
        // store 表主键与渠道商账号 id 同值, 复用按门店主键的批量查询
        List<StoreInfoRpcVO> storeList = storeFacade.batchQueryStoreInfo(StoreBatchRpcQuery.of(List.of(channelId)));
        if (CollUtil.isEmpty(storeList)) {
            return null;
        }
        StoreInfoRpcVO rpcVO = CollUtil.getFirst(storeList);
        StoreBriefVO vo = new StoreBriefVO();
        vo.setId(rpcVO.getId());
        vo.setName(rpcVO.getName());
        vo.setLogo(rpcVO.getLogo());
        return vo;
    }

    @Override
    public boolean edit(Long accountId, Long storeType, String storeName, String address) {
        StoreRegisterReq req = new StoreRegisterReq();
        req.setChannelId(accountId);
        req.setStoreType(storeType);
        req.setStoreName(storeName);
        req.setAddress(address);
        return storeFacade.edit(req);
    }
}
