package com.newzkl.platform.base.biz.market.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketRelationDO;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsRelationQuery;
import com.newzkl.platform.base.biz.market.model.query.market.AppBindMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.SupplierMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.vo.market.BindMarketGoodsRes;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketGoodsCategoryRes;
import com.newzkl.platform.base.biz.market.model.vo.relation.SupplierMarketGoodsRes;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.facade.ApiChannelSpuRelationVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 市场关系 DAO
 *
 * @author KC
 */
@Mapper
@Repository
public interface MarketRelationDAO extends BaseMapper<MarketRelationDO> {

    /**
     * 绑定市场商品分页
     */
    Page<BindMarketGoodsRes> queryMarketGoods(Page<?> page, @Param("query") AppBindMarketGoodsQuery query);

    Page<GoodsRelationListVO> queryGoodsRelationList(Page<?> page, @Param("req") GoodsListQuery req);

    /**
     * 查询供应商绑定市场的商品
     *
     * @param page 分页条件
     * @param supplierId 供应商账号 ID
     * @param query 商品筛选与排序条件
     * @return 去重后的商品分页
     */
    Page<SupplierMarketGoodsRes> supplierMarketGoods(Page<?> page, @Param("supplierId") Long supplierId,
                                                    @Param("query") SupplierMarketGoodsQuery query);

    /**
     * 查询市场商品分类
     *
     * @param marketId 市场 ID
     * @param categoryType 分类关系类型
     * @return 市场关联的商品分类
     */
    List<MarketGoodsCategoryRes> marketGoodsCategories(@Param("marketId") Long marketId,
                                                       @Param("categoryType") int categoryType);

    /**
     * 查询市场商品所属分类 ID
     *
     * @param marketId 市场 ID
     * @return 去重后的分类 ID 列表
     */
    List<Long> representedCategoryIds(@Param("marketId") Long marketId);

    /**
     * 候选中属于渠道商绑定市场的可选商品 ID
     *
     * @param channelId 渠道商账号 ID
     * @param spuIds 候选商品 ID 列表
     * @return 候选中可选的商品 ID 子集 无绑定或市场无该商品返回空列表
     */
    List<Long> channelSelectableSpuIds(@Param("channelId") Long channelId, @Param("spuIds") List<Long> spuIds);


    /**
     * 构建市场关系查询条件
     *
     * @param query 查询条件 DTO
     * @return 查询条件包装, 恒非 null
     */
    default BaseLambdaQueryWrapper<MarketRelationDO> getLw(GoodsRelationQuery query) {
        BaseLambdaQueryWrapper<MarketRelationDO> wrapper = new BaseLambdaQueryWrapper<>(MarketRelationDO.class);
        wrapper.notEmptyIn(MarketRelationDO::getTargetId, query.getTargetIdList());
        wrapper.notEmptyIn(MarketRelationDO::getMarketId, query.getMarketIdList());
        wrapper.notEmptyEq(MarketRelationDO::getRelationType, query.getRelationType());
        wrapper.orderBy(query);
        return wrapper;
    }

}
