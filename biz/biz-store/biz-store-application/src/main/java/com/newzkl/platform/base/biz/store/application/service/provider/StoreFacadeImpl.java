package com.newzkl.platform.base.biz.store.application.service.provider;

import cn.hutool.core.lang.Opt;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreDomain;
import com.newzkl.platform.base.biz.store.domain.store.service.StoreAccountDomain;
import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.biz.store.facade.model.StoreRegisterReq;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreDTO;
import com.newzkl.platform.base.biz.store.model.store.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.store.req.StoreReq;

import com.newzkl.platform.base.common.core.model.constants.TokenConstants;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @author muc_fang
 * @Description: 运营商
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
        storeReq.setLogo("https://zztp.zzxyg88.com/stores/storeLogo.png");

        return storeDomain.storeSave(storeReq) > 0;
    }

    @Override
    public List<StoreInfoRpcVO> batchQueryStoreInfo(List<Long> storeIdList) {
        StoreQuery storeQuery = new StoreQuery();
        storeQuery.setIdList(storeIdList);
        storeQuery.resetQueryList();
        return TransferUtils.transfers(storeDomain.storePage(storeQuery).getRecords(), StoreInfoRpcVO.class);
    }

    @Override
    public StoreInfoRpcVO storeByChannelId(Long channelId) {
        if (channelId == null) {
            return null;
        }
        StoreDTO storeDTO = storeDomain.getStoreByChannelId(channelId);
        if (storeDTO == null) {
            return null;
        }
        StoreInfoRpcVO vo = new StoreInfoRpcVO();
        vo.setId(storeDTO.getId());
        vo.setName(storeDTO.getName());
        vo.setLogo(storeDTO.getLogo());
        vo.setStyleCode(storeDTO.getStyleCode());
        return vo;
    }

    @Override
    public StoreInfoRpcVO storeById(Long storeId) {
        if (storeId == null) {
            return null;
        }
        return TransferUtils.transfer(storeDomain.store(storeId), StoreInfoRpcVO::new);
    }

    @Override
    public Long defaultStoreId(Long accountId) {
        return storeAccountDomain.getDefultStoreId(accountId);
    }

    @Override
    public void updateStyleCode(Long storeId, String styleCode) {
        StoreReq req = new StoreReq();
        req.setId(storeId);
        req.setStyleCode(styleCode);
        storeDomain.storeSave(req);
    }
}
