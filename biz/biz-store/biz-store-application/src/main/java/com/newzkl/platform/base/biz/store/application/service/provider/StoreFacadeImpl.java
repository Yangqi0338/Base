package com.newzkl.platform.base.biz.store.application.service.provider;

import cn.hutool.core.lang.Opt;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreAccountDomain;
import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.model.DefaultStoreRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreBatchRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreChannelRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.biz.store.facade.model.StoreRegisterReq;
import com.newzkl.platform.base.biz.store.facade.model.StoreRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreStyleCodeRpcReq;
import com.newzkl.platform.base.biz.store.facade.model.StoreTotalSellNumRpcReq;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreReq;

import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @author muc_fang
 * @Description: 门店 Facade 实现
 * @date 2023/12/1213:47
 */
@Component
@Setter(onMethod_ = @Autowired)
@Slf4j
public class StoreFacadeImpl implements StoreFacade {

    @Autowired
    private StoreDomain storeDomain;

    @Autowired
    private StoreAccountDomain storeAccountDomain;

    @Override
    public boolean openStore(StoreRegisterReq req) {
        Long accountId = req.getChannelId();

        StoreReq storeReq = new StoreReq();
        storeReq.setId(accountId);
        storeReq.setChannelId(accountId);
        storeReq.setName(Opt.ofNullable(req.getStoreName()).orElse("主营门店"));
        storeReq.setAddress(req.getAddress());
        storeReq.setType(req.getStoreType());
        storeReq.setContactName(req.getContactName());
        storeReq.setContactPhone(req.getContactPhone());
        storeReq.setLogo("https://zztp.zzxyg88.com/stores/storeLogo.png");

        return storeDomain.storeSave(storeReq) > 0;
    }

    @Override
    public boolean edit(StoreRegisterReq req) {
        Long accountId = req.getChannelId();

        StoreReq storeReq = new StoreReq();
        storeReq.setId(accountId);
        storeReq.setChannelId(accountId);
        storeReq.setName(Opt.ofNullable(req.getStoreName()).orElse("主营门店"));
        storeReq.setAddress(req.getAddress());
        storeReq.setType(req.getStoreType());
        storeReq.setContactName(req.getContactName());
        storeReq.setContactPhone(req.getContactPhone());

        return storeDomain.storeEdit(storeReq) > 0;
    }

    @Override
    public List<StoreInfoRpcVO> batchQueryStoreInfo(StoreBatchRpcQuery query) {
        StoreQuery storeQuery = new StoreQuery();
        storeQuery.setIdList(query.getStoreIdList());
        storeQuery.resetQueryList();
        return TransferUtils.transfers(storeDomain.storePage(storeQuery).getRecords(), StoreInfoRpcVO.class);
    }

    @Override
    public StoreInfoRpcVO storeByChannelId(StoreChannelRpcQuery query) {
        Long channelId = query.getChannelId();
        if (channelId == null) {
            return null;
        }
        StoreDTO storeDTO = storeDomain.getStoreByChannelId(channelId);
        if (storeDTO == null) {
            return null;
        }
        StoreInfoRpcVO vo = new StoreInfoRpcVO();
        vo.setId(storeDTO.getId());
        vo.setChannelId(storeDTO.getChannelId());
        vo.setName(storeDTO.getName());
        vo.setLogo(storeDTO.getLogo());
        vo.setStyleCode(storeDTO.getStyleCode());
        return vo;
    }

    @Override
    public StoreInfoRpcVO storeById(StoreRpcQuery query) {
        Long storeId = query.getStoreId();
        if (storeId == null) {
            return null;
        }
        return TransferUtils.transfer(storeDomain.store(storeId), StoreInfoRpcVO::new);
    }

    @Override
    public Long defaultStoreId(DefaultStoreRpcQuery query) {
        return storeAccountDomain.getDefaultStoreId(query.getAccountId());
    }

    @Override
    public void updateStyleCode(StoreStyleCodeRpcReq rpcReq) {
        StoreReq req = new StoreReq();
        req.setId(rpcReq.getStoreId());
        req.setStyleCode(rpcReq.getStyleCode());
        storeDomain.storeSave(req);
    }


}
