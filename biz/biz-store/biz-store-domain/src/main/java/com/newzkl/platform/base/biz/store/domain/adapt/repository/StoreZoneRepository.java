package com.newzkl.platform.base.biz.store.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.dto.StoreZone;
import com.newzkl.platform.base.biz.store.model.query.StoreZoneQuery;
import com.newzkl.platform.base.biz.store.model.res.StoreZoneRes;

import java.util.List;

/**
 * 门店专区仓储接口
 *
 * @author KC
 */
public interface StoreZoneRepository {

    /**
     * 专区分页（仅专区本地数据行）
     *
     * @param req 查询参数
     * @return 专区分页
     */
    Page<StoreZoneRes> storeZonePage(StoreZoneQuery req);

    /**
     * 新增专区行
     *
     * @param storeZone 专区数据
     */
    void create(StoreZone storeZone);

    /**
     * 修改专区行
     *
     * @param storeZone 专区数据
     */
    void update(StoreZone storeZone);

    /**
     * 批量新增商品快照行
     *
     * @param goodsList 商品快照数据
     */
    void batchCreateGoods(List<StoreZone> goodsList);

    /**
     * 按上级专区id删除商品快照行
     *
     * @param pid 上级专区id
     */
    void deleteGoodsByPid(Long pid);

    /**
     * 新增商品个数
     *
     * @param storeZoneCode 专区code
     * @param increaseNum   增量
     */
    void increaseGoodsNum(String storeZoneCode, Integer increaseNum);

    /**
     * 新增订单个数
     *
     * @param storeZoneCode 专区code
     * @param increaseNum   增量
     */
    void increaseOrderNum(String storeZoneCode, Integer increaseNum);
}
