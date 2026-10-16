package com.newzkl.platform.base.biz.market.domain.relation;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.relation.ChannelSelectionScopeDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsDistributionDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsRelationQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListPageQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.MarketGoodsPageQuery;
import com.newzkl.platform.base.biz.market.model.req.relation.PlatformQueryMarketNotAddGoodsReq;
import com.newzkl.platform.base.biz.market.model.req.relation.SaveGoodsRelationReq;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.common.ddd.facade.ApiChannelSpuRelationVO;
import com.newzkl.platform.base.common.ddd.facade.SpuRelevancyMarketVO;

import java.util.List;

/**
 * @author niu
 * @description: 商品关系接口
 * @date 2023/12/6 14:52
 */
public interface GoodsRelationDomain {

    /**
     * 保存商品关系
     */
    List<Long> saveGoodsRelation(SaveGoodsRelationReq req);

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
     * 平台查询市场商品
     */
    Page<GoodsRelationListVO> platformQueryMarketGoodsList(GoodsListPageQuery req);

    /**
     * 渠道商查询选品列表
     */
    Page<GoodsRelationListVO> channelQuerySelectGoodsList(MarketGoodsPageQuery req);

    /**
     * 查询客户绑定市场商品关系列表
     */
    Page<GoodsRelationListVO> queryClientBindMarketGoodsRelationList(GoodsListPageQuery req);

    /**
     * 平台市场添加商品查询商品列表
     */
    Page<GoodsRelationListVO> platformQueryMarketNotAddGoodsList(PlatformQueryMarketNotAddGoodsReq req);

    /**
     * 渠道商选品查询市场商品
     */
    Page<GoodsRelationListVO> channelMarketNotSelectedGoodsList(PlatformQueryMarketNotAddGoodsReq req);

    /**
     * 渠道商取消选品
     */
    void channelCancelSelected(Long id);
    /**
     * API选品关系
     */
    Page<ApiChannelSpuRelationVO> channelSpuRelationList(GoodsListPageQuery query);

    /**
     * 更新市场商品标签 (按账号+商品查询)
     */
    void updateMarketGoodsLabel(Long accountId, Long goodsId, String productLabel);

    /**
     * 反查订阅指定 SPU 的渠道商账户ID列表
     *
     * <p>整合后单表: MARKET_GOODS 行取 market_id, 再查同表 MARKET_CHANNEL 行
     * (target_id=渠道商id)</p>
     *
     * @param spuId SPU 主键
     * @return 渠道商账户ID列表 无订阅返回空列表
     */
    List<Long> channelIdListBySpuId(Long spuId);

    /**
     * 按渠道商选品范围回筛候选商品（绑定市场时只判定入参这批商品）
     *
     * @param channelId 渠道商账号 ID
     * @param spuIds 候选商品 ID 列表
     * @return 范围标记 + 候选中属于选品范围的商品 ID 子集（ALL_PLATFORM 时商品集等同入参）
     */
    ChannelSelectionScopeDTO filterSelectionScope(Long channelId, List<Long> spuIds);

    /**
     * 查询并校验渠道商铺货商品
     *
     * @param channelId 渠道商账号ID
     * @param spuId SPU主键
     * @return 当前选品范围内的商品, 不存在或来源失效时返回null
     */
    GoodsDistributionDTO queryGoodsDistribution(Long channelId, Long spuId);
}
