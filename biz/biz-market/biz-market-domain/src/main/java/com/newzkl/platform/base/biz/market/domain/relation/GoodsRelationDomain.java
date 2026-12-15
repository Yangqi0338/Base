package com.newzkl.platform.base.biz.market.domain.relation;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.relation.ChannelSelectionScopeDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsDistributionDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.MarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.req.relation.SaveGoodsRelationReq;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;

import java.util.List;

/**
 * 商品关系领域服务
 *
 * @author niu
 * @description: 商品关系领域服务
 * @date
 */
public interface GoodsRelationDomain {

    /**
     * 保存商品关系
     */
    List<Long> saveGoodsRelation(SaveGoodsRelationReq req);

    /**
     * 不分页查询商品关系列表
     */
    List<MarketGoodsRelationDTO> queryGoodsRelationListByDTO(MarketRelationQuery query);

    /**
     * 平台查询市场商品
     */
    Page<GoodsRelationListVO> platformQueryMarketGoodsList(GoodsListQuery req);

    /**
     * 渠道商查询选品列表
     */
    Page<GoodsRelationListVO> channelQuerySelectGoodsList(MarketGoodsQuery req);

    /**
     * 渠道商取消选品
     */
    void channelCancelSelected(Long id);

    /**
     * 反查订阅指定 SPU 的渠道商账户ID列表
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
     * @return 范围标记 + 候选中属于选品范围的商品 ID 子集（专属市场商品及按配置获授权的普通市场商品）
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

    /** 下架只发送状态，已铺货渠道即使已失去选品资格也需要停止销售。 */
    List<Long> downstreamForRemoval(Long spuId);
}
