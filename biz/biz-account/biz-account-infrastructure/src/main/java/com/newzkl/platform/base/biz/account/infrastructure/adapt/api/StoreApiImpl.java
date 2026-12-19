package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreBriefVO;
import com.newzkl.platform.base.biz.store.facade.StoreAccountFacade;
import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountBatchRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreAccountRelationRpcVO;
import com.newzkl.platform.base.biz.store.facade.model.StoreBatchRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.biz.store.facade.model.StoreRegisterReq;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service("accountStoreApi")
public class StoreApiImpl implements StoreApi {

    @RpcReference
    private StoreFacade storeFacade;

    @RpcReference
    private StoreAccountFacade storeAccountFacade;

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
    public Map<Long, StoreBriefVO> storeBriefByAccountIds(List<Long> accountIdList) {
        if (CollUtil.isEmpty(accountIdList)) {
            return Collections.emptyMap();
        }
        List<StoreAccountRelationRpcVO> relationList = storeAccountFacade.batchQueryByAccountIds(
                StoreAccountBatchRpcQuery.of(accountIdList));
        if (CollUtil.isEmpty(relationList)) {
            return Collections.emptyMap();
        }
        Map<Long, StoreBriefVO> storeMap = new HashMap<>();
        for (StoreAccountRelationRpcVO relation : relationList) {
            if (relation == null || relation.getAccountId() == null || relation.getStoreId() == null) {
                continue;
            }
            StoreBriefVO storeBrief = new StoreBriefVO();
            storeBrief.setId(relation.getStoreId());
            storeBrief.setName(relation.getStoreName());
            storeMap.put(relation.getAccountId(), storeBrief);
        }
        return storeMap;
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
