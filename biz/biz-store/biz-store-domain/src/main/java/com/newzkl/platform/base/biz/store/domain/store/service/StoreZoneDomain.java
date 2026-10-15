package com.newzkl.platform.base.biz.store.domain.store.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.req.StoreZoneCreateReq;
import com.newzkl.platform.base.biz.store.model.query.StoreZoneQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreZoneUpdateReq;
import com.newzkl.platform.base.biz.store.model.res.StoreZoneRes;

/**
 * 门店专区
 */
public interface StoreZoneDomain {

    Page<StoreZoneRes> storeZonePage(StoreZoneQuery req);

    void create(StoreZoneCreateReq req);

    void update(StoreZoneUpdateReq req);

    /**
     * 新增商品个数
     */
    void increaseGoodsNum(String storeZoneCode, Integer increaseNum);

    /**
     * 新增订单个数
     */
    void increaseOrderNum(String storeZoneCode, Integer increaseNum);

}
