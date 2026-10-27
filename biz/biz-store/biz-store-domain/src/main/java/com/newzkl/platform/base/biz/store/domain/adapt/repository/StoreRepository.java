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

    /**
     * 原子累加门店累计总销量
     *
     * <p>只增不减, 退款不处理; {@code delta <= 0} 不执行</p>
     *
     * @param storeId 门店ID
     * @param delta   本次累加数量
     */
    void increaseTotalSellNum(Long storeId, Long delta);
}
