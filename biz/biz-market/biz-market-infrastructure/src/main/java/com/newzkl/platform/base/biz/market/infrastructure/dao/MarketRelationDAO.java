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
     * 构建市场关系查询条件
     *
     * <p>合并原 {@code getLwByTargetId} / {@code getLwByMarketIdList} / {@code getLwByClientBindMarket} /
     * {@code getLwByBindAccountId} / {@code getLwByMarketUser}:</p>
     * <ul>
     *   <li>target_id: {@link GoodsRelationQuery#getGoodsIdList()} (单值用 {@code setGoodsId}/{@code setTargetId})</li>
     *   <li>market_id: {@link GoodsRelationQuery#getMarketIdList()} (单值用 {@code setMarketId})</li>
     *   <li>relation_type: {@link GoodsRelationQuery#getRelationType()}; 原 MARKET_CHANNEL 常量由调用方写入</li>
     * </ul>
     * <p>可映射到 market_relation 表的字段:
     * target_id / market_id / relation_type / create_time 排序;
     * 不可映射（属于关联商品表, 跳过）:
     * goodsName / categoryId / spuState / salePriceL / salePriceR / priceSort / profitSort</p>
     *
     * <p>排序: idSortEnabled 为 false 时不追加排序 (原按字段查询无排序); 否则按 timeSort
     * (1 升序, 其余降序, 默认降序) 对 id 排序, 与原 getLw 一致。</p>
     *
     * @param query 查询条件 DTO
     * @return 查询条件包装, 恒非 null
     */
    default LambdaQueryWrapper<MarketRelationDO> getLw(GoodsRelationQuery query) {
        BaseLambdaQueryWrapper<MarketRelationDO> wrapper = new BaseLambdaQueryWrapper<>(MarketRelationDO.class);
        wrapper.notEmptyIn(MarketRelationDO::getTargetId, query.getGoodsIdList());
        wrapper.notEmptyIn(MarketRelationDO::getMarketId, query.getMarketIdList());
        wrapper.notEmptyEq(MarketRelationDO::getRelationType, query.getRelationType());
        if (Boolean.FALSE.equals(query.getIdSortEnabled())) {
            return wrapper;
        }
        // 时间排序：1 升序 2 降序，默认降序
        if (query.getTimeSort() != null && query.getTimeSort() == 1) {
            wrapper.orderByAsc(MarketRelationDO::getId);
        } else {
            wrapper.orderByDesc(MarketRelationDO::getId);
        }
        return wrapper;
    }

}
