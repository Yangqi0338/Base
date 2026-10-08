package com.newzkl.platform.base.biz.store.domain.store.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreDTO;
import com.newzkl.platform.base.biz.store.model.store.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.store.req.StoreReq;
import com.newzkl.platform.base.biz.store.model.store.res.StoreSearchRes;
import com.newzkl.platform.base.biz.store.model.store.res.StoreRes;

/**
* 门店
* @author fang
*/
public interface StoreDomain {

    Long storeSave(StoreReq storeReq);
    int storeEdit(StoreReq storeReq);
    StoreDTO store(Long storeId);

    Page<StoreRes> storePage(StoreQuery query);

    StoreDTO getStoreByChannelId(Long channelId);

    Page<StoreSearchRes> storeSearchPage(StoreQuery query);
}
