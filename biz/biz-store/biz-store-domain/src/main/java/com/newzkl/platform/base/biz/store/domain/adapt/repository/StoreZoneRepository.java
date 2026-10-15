package com.newzkl.platform.base.biz.store.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.dto.StoreZone;
import com.newzkl.platform.base.biz.store.model.query.StoreZoneQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreZoneRes;

/**
 * 门店专区仓储接口
 */
public interface StoreZoneRepository {
    Page<StoreZoneRes> storeZonePage(StoreZoneQuery req);

    void create(StoreZone storeZone);

    void update(StoreZone transfer);

    /**
     * 新增商品个数
     */
    void increaseGoodsNum(String storeZoneCode, Integer increaseNum);

    /**
     * 新增订单个数
     */
    void increaseOrderNum(String storeZoneCode, Integer increaseNum);
}