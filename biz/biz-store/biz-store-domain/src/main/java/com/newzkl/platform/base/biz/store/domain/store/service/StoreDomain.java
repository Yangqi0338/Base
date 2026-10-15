package com.newzkl.platform.base.biz.store.domain.store.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreReq;
import com.newzkl.platform.base.biz.store.model.res.StoreSearchRes;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;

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
