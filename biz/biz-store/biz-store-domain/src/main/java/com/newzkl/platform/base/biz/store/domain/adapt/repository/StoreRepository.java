package com.newzkl.platform.base.biz.store.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.store.entity.Store;
import com.newzkl.platform.base.biz.store.model.store.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.store.res.StoreSearchRes;
import com.newzkl.platform.base.biz.store.model.store.res.StoreRes;

import java.util.List;
import java.util.Map;

/**
* 门店
* @author fang
*/
public interface StoreRepository {

    Long storeSave(Store store);
    int storeEdit(Store store);
    Store store(Long storeId);
    List<Store> storeList(List<Long> storeIdList);

    Store storeByChannelId(Long accountId);

    Page<StoreRes> storePage(StoreQuery storeQueryReq);

    void cancelModelShop();

    Page<StoreSearchRes> storeSearchPage(StoreQuery storeQueryReq);

    List<Store> getStoreList(Store store);
}
