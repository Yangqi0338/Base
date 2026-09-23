package com.newzkl.platform.base.biz.market.infrastructure.dao;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketRelationDO;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsRelationQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListPageQuery;
import com.newzkl.platform.base.biz.market.model.req.relation.PlatformQueryMarketNotAddGoodsReq;
import com.newzkl.platform.base.biz.market.model.vo.market.BindMarketGoodsRes;
import com.newzkl.platform.base.biz.market.model.query.market.AppBindMarketGoodsPageQuery;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.facade.ApiChannelSpuRelationVO;
import com.newzkl.platform.base.common.ddd.facade.SpuRelevancyMarketVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 市场关系 DAO (整合 market_goods_relation + market_bind)
 *
 * @author KC
 */
@Mapper
@Repository
public interface MarketRelationDAO extends BaseMapper<MarketRelationDO> {

    /**
     * 统计SPU关联的市场数量
     * @param spuIdList SPU ID列表
     * @return key: 商品ID, value: 关联的市场数量
     */
    List<SpuRelevancyMarketVO> getSpuRelevancyMarketNum(@Param("spuIdList") List<Long> spuIdList);

    /**
     * 绑定市场商品分页 (mb = MARKET_CHANNEL 行, mgr = MARKET_GOODS 行)
     */
    Page<BindMarketGoodsRes> queryMarketGoods(Page<?> page, @Param("query") AppBindMarketGoodsPageQuery query);

    Page<GoodsRelationListVO> queryGoodsRelationList(Page<?> page, @Param("req") GoodsListPageQuery req);

    Page<GoodsRelationListVO> queryClientBindMarketGoodsRelationList(Page<?> page, @Param("req") GoodsListPageQuery req);

    /**
     * 平台添加市场商品 查询商品
     * @param req
     * @return
     */
    Page<GoodsRelationListVO> platformQueryMarketNotAddGoodsList(Page<?> page, @Param("req") PlatformQueryMarketNotAddGoodsReq req);

    Page<GoodsRelationListVO> channelMarketNotSelectedGoodsList(Page<?> page, @Param("req") PlatformQueryMarketNotAddGoodsReq req);

    Page<ApiChannelSpuRelationVO> channelSpuRelationList(Page<?> page, @Param("req") GoodsListPageQuery req);

    /**
     * 候选中属于渠道商绑定市场的可选商品 ID（一条 join: 市场绑定 ⋈ 市场商品关系）
     *
     * <p>只判定入参这批候选商品，不返回市场全量可选商品</p>
     *
     * @param channelId 渠道商账号 ID
     * @param spuIds 候选商品 ID 列表
     * @return 候选中可选的商品 ID 子集 无绑定或市场无该商品返回空列表
     */
    List<Long> channelSelectableSpuIds(@Param("channelId") Long channelId, @Param("spuIds") List<Long> spuIds);


    /**
     * 根据 GoodsRelationQueryDTO 构建查询条件包装器
     * <p>
     * 可映射到 market_relation 表的字段：
     *   targetId / targetIdList -> target_id
     *   marketId                -> market_id
     *   relationType            -> relation_type
     *   timeSort                -> create_time 排序
     * 不可映射（属于关联商品表，跳过）：
     *   goodsName / categoryId / spuState / salePriceL / salePriceR / priceSort / profitSort
     * </p>
     *
     * @param query 查询条件 DTO
     * @return LambdaQueryWrapper
     */
    default LambdaQueryWrapper<MarketRelationDO> getLw(GoodsRelationQuery query) {
        LambdaQueryWrapper<MarketRelationDO> wrapper = new BaseLambdaQueryWrapper<MarketRelationDO>()
                .notEmptyIn(MarketRelationDO::getTargetId, query.getGoodsIdList())
                .notEmptyIn(MarketRelationDO::getMarketId, query.getMarketIdList())
                .notEmptyEq(MarketRelationDO::getRelationType, query.getRelationType());
        // 时间排序：1 升序 2 降序，默认降序
        if (query.getTimeSort() != null && query.getTimeSort() == 1) {
            wrapper.orderByAsc(MarketRelationDO::getId);
        } else {
            wrapper.orderByDesc(MarketRelationDO::getId);
        }
        return wrapper;
    }

}
