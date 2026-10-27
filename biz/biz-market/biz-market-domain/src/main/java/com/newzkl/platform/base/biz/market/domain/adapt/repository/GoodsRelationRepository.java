package com.newzkl.platform.base.biz.market.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsRelationQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListPageQuery;
import com.newzkl.platform.base.biz.market.model.req.relation.PlatformQueryMarketNotAddGoodsReq;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketRelationExpand;
import com.newzkl.platform.base.common.ddd.facade.ApiChannelSpuRelationVO;
import com.newzkl.platform.base.common.ddd.facade.SpuRelevancyMarketVO;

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
     * 商品关联的市场数量
     */
    List<SpuRelevancyMarketVO> getSpuRelevancyMarketNum(List<Long> spuIdList);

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
    Page<GoodsRelationListVO> queryGoodsRelationList(GoodsListPageQuery req);

    Page<GoodsRelationListVO> queryClientBindMarketGoodsRelationList(GoodsListPageQuery req);

    Page<GoodsRelationListVO> platformQueryMarketNotAddGoodsList(PlatformQueryMarketNotAddGoodsReq req);

    Page<GoodsRelationListVO> channelMarketNotSelectedGoodsList(PlatformQueryMarketNotAddGoodsReq req);

    Page<ApiChannelSpuRelationVO> channelSpuRelationList(GoodsListPageQuery query);

    void updateMarketGoodsLabel(Long id, MarketRelationExpand expand);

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
}
