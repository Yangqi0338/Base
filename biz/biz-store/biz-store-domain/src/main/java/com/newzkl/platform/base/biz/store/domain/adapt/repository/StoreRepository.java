package com.newzkl.platform.base.biz.store.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;

import java.util.List;

/**
* 门店
* @author fang
*/
public interface StoreRepository {

    Long storeSave(StoreDTO storeDTO);
    int storeEdit(StoreDTO storeDTO);
    StoreDTO store(StoreQuery query);
    List<StoreDTO> storeList(StoreQuery query);
    Page<StoreDTO> storePage(StoreQuery storeQueryReq);
}
