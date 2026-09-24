package com.newzkl.platform.base.biz.store.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreDTO;
import com.newzkl.platform.base.biz.store.model.store.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.store.res.StoreSearchRes;
import com.newzkl.platform.base.biz.store.model.store.res.StoreRes;

import java.util.List;

/**
* 门店
* @author fang
*/
public interface StoreRepository {

    Long storeSave(StoreDTO storeDTO);
    int storeEdit(StoreDTO storeDTO);
    StoreDTO store(Long storeId);
    List<StoreDTO> storeList(List<Long> storeIdList);

    StoreDTO storeByChannelId(Long accountId);

    Page<StoreRes> storePage(StoreQuery storeQueryReq);

    void cancelModelShop();

    Page<StoreSearchRes> storeSearchPage(StoreQuery storeQueryReq);

    List<StoreDTO> getStoreList(StoreDTO storeDTO);
}
