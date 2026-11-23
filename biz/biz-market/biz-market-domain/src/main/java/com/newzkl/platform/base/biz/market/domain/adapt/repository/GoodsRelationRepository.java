package com.newzkl.platform.base.biz.market.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsRelationQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.SupplierMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.req.relation.PlatformQueryMarketNotAddGoodsReq;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketGoodsCategoryRes;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketRelationExpand;
import com.newzkl.platform.base.biz.market.model.vo.relation.SupplierMarketGoodsRes;
import com.newzkl.platform.base.common.ddd.facade.ApiChannelSpuRelationVO;
import com.newzkl.platform.base.common.ddd.facade.SpuRelevancyMarketVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;

import java.util.List;

/**
 * 商品关系数据仓库
 *
 * @author niu
 * @description: 商品关系数据仓库
 * @date
 */
public interface GoodsRelationRepository {

    /**
     * 分页查询商品关系列表
     */
    Page<MarketGoodsRelationDTO> queryGoodsRelationPage(GoodsRelationQuery query);

    /**
     * 不分页查询商品关系列表
     */
    List<MarketGoodsRelationDTO> queryGoodsRelationListByDTO(GoodsRelationQuery query);

    /**
     * 新增商品关系
     */
    void batchSaveGoodsRelation(List<MarketGoodsRelationDTO> marketGoodsRelations);

    /**
     * 平台查询市场商品
     */
    Page<GoodsRelationListVO> queryGoodsRelationList(GoodsListQuery req);

    /**
     * 反查订阅指定 SPU 的渠道商账户ID列表
     *
     * @param spuId SPU 主键
     * @return 渠道商账户ID列表 无订阅返回空列表
     */
    List<Long> channelIdListBySpuId(Long spuId);

    /**
     * 候选中属于渠道商绑定市场的可选商品 ID
     *
     * @param channelId 渠道商账号 ID
     * @param spuIds 候选商品 ID 列表
     * @return 候选中可选的商品 ID 子集 无绑定或市场无该商品返回空列表
     */
    List<Long> channelSelectableSpuIds(Long channelId, List<Long> spuIds);
    /**
     * 查询供应商绑定市场的商品
     *
     * @param supplierId 供应商账号 ID
     * @param query 商品筛选、排序与分页条件
     * @return 去重后的商品分页
     */
    Page<SupplierMarketGoodsRes> supplierMarketGoods(Long supplierId, SupplierMarketGoodsQuery query);

    /**
     * 查询市场商品分类
     *
     * @param marketId 市场 ID
     * @return 市场关联的商品分类
     */
    List<MarketGoodsCategoryRes> marketGoodsCategories(Long marketId);

    /**
     * 查询市场商品所属分类 ID
     *
     * @param marketId 市场 ID
     * @return 去重后的分类 ID 列表
     */
    List<Long> representedCategoryIds(Long marketId);

    /**
     * 移除指定市场关系
     *
     * @param marketId 市场 ID
     * @param type 市场关系类型
     * @param targetIds 关联对象 ID 列表
     * @return 移除的市场关系数量
     */
    int removeMarketRelations(Long marketId, GoodsRelationEnum.GoodsRelation type, List<Long> targetIds);
}
