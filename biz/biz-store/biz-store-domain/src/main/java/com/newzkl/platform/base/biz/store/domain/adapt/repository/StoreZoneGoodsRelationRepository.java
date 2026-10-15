package com.newzkl.platform.base.biz.store.domain.adapt.repository;

import com.newzkl.platform.base.biz.store.model.dto.StoreZoneGoodsRelation;

import java.util.List;

/**
 * 门店专区商品关系仓储接口
 */
public interface StoreZoneGoodsRelationRepository {
    void createBatchRelation(List<StoreZoneGoodsRelation> relationList);

}