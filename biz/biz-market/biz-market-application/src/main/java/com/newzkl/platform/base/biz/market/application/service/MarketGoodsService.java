package com.newzkl.platform.base.biz.market.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.query.relation.SupplierMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.req.relation.SaveGoodsRelationReq;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketGoodsCategoryRes;
import com.newzkl.platform.base.biz.market.model.vo.relation.SupplierMarketGoodsRes;

import java.util.List;

/**
 * 市场商品应用服务
 *
 * @author KC
 */
public interface MarketGoodsService {

    /**
     * 市场添加商品（平台侧）
     *
     * <p>已关联商品不会重复添加</p>
     *
     * @param req 保存商品关系请求
     */
    void saveMarketGoodsRelation(SaveGoodsRelationReq req);

    /**
     * 查询当前供应商绑定市场的商品
     *
     * @param query 商品筛选、排序与分页条件
     * @return 商品分页
     */
    Page<SupplierMarketGoodsRes> supplierMarketGoods(SupplierMarketGoodsQuery query);

    /**
     * 查询当前供应商绑定市场的商品分类
     *
     * @param supplierId 供应商账号 ID
     * @return 去重后的商品分类
     */
    List<MarketGoodsCategoryRes> marketGoodsCategories(Long supplierId);
}
