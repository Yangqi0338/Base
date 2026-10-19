package com.newzkl.platform.base.biz.market.domain.relation.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.api.FinanceApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.MarketRepository;
import com.newzkl.platform.base.biz.market.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.biz.market.model.dto.relation.ChannelSelectionScopeDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsDistributionDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsRelationQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListPageQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.MarketGoodsPageQuery;
import com.newzkl.platform.base.biz.market.model.req.market.BindMarketListReq;
import com.newzkl.platform.base.biz.market.model.req.relation.PlatformQueryMarketNotAddGoodsReq;
import com.newzkl.platform.base.biz.market.model.req.relation.SaveGoodsRelationReq;
import com.newzkl.platform.base.biz.market.model.vo.market.BindMarketVO;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketRelationExpand;
import com.newzkl.platform.base.common.ddd.facade.ApiChannelSpuRelationVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
import com.newzkl.platform.base.common.ddd.facade.SpuRelevancyMarketVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author niu
 * @description: 商品关系维护接口实现
 * @date 2023/12/6 15:30
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class GoodsRelationDomainImpl implements GoodsRelationDomain {

    private final GoodsRelationRepository goodsRelationRepository;
    private final MarketRepository marketRepository;
    private final StoreGoodsApi storeGoodsApi;
    private final FinanceApi financeApi;
    private final GoodsApi goodsApi;

    /** 商品销量提供方(反向扩展点): 未装配时跳过销量回填 */
    private final ObjectProvider<GoodsSalesProvider> goodsSalesProvider;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> saveGoodsRelation(SaveGoodsRelationReq req) {
        List<MarketGoodsRelationDTO> marketGoodsRelations = new ArrayList<>();
        // 同批去重去空: 请求内重复 id 会在落库前检查中双双通过, 造成重复关系与计数虚增
        List<Long> goodsIds = req.getGoodsIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        goodsIds.forEach(x -> {
            GoodsRelationQuery query = new GoodsRelationQuery();
            query.setMarketId(req.getMarketId());
            query.setRelationType(req.getRelationType());
            query.setGoodsId(x);
            if (CollUtil.isEmpty(goodsRelationRepository.queryGoodsRelationListByDTO(query))) {
                MarketGoodsRelationDTO marketGoodsRelation = new MarketGoodsRelationDTO();
                marketGoodsRelation.setGoodsId(x);
                marketGoodsRelation.setMarketId(req.getMarketId());
                marketGoodsRelation.setRelationType(req.getRelationType());
                marketGoodsRelation.setExpand(req.getExpand());
                marketGoodsRelations.add(marketGoodsRelation);
            }
        });
        if (CollectionUtil.isNotEmpty(marketGoodsRelations)) {
            goodsRelationRepository.batchSaveGoodsRelation(marketGoodsRelations);
        }

        return marketGoodsRelations.stream().map(MarketGoodsRelationDTO::getGoodsId).collect(Collectors.toList());
    }

    @Override
    public Page<MarketGoodsRelationDTO> queryGoodsRelationPage(GoodsRelationQuery query) {
        return goodsRelationRepository.queryGoodsRelationPage(query);
    }

    @Override
    public List<MarketGoodsRelationDTO> queryGoodsRelationListByDTO(GoodsRelationQuery query) {
        return goodsRelationRepository.queryGoodsRelationListByDTO(query);
    }

    @Override
    public List<SpuRelevancyMarketVO> getSpuRelevancyMarketNum(List<Long> spuIdList) {
        return goodsRelationRepository.getSpuRelevancyMarketNum(spuIdList);
    }

    @Override
    public Page<GoodsRelationListVO> platformQueryMarketGoodsList(GoodsListPageQuery req) {
        return goodsRelationRepository.queryGoodsRelationList(req);
    }

    @Override
    public Page<GoodsRelationListVO> channelQuerySelectGoodsList(MarketGoodsPageQuery req) {
        Long channelId = SecurityUtils.getAccountId();

        // 1. 查询渠道商配置
        ChannelEnum.PalletScope palletScope = financeApi.getPalletScope(channelId);

        SpuQuery spuQuery = new SpuQuery().reset(req);
        spuQuery.setName(req.getGoodsName());
        spuQuery.setSortField(req.getSortField());
        spuQuery.setSortMode(req.getSortMode());
        if (ChannelEnum.PalletScope.BIND_MARKET == palletScope) {
            // 绑定的市场商品：查询绑定了什么市场，市场有什么商品，将并集的 spu id 传入 spu facade
            List<MarketGoodsRelationDTO> relationList = queryBindMarketGoods(req, channelId);
            List<Long> allSpuIds = relationList.stream().map(MarketGoodsRelationDTO::getGoodsId).distinct().toList();
            spuQuery.setIdList(allSpuIds);
        }

        // 全平台商品：通过 facade 获取全部 spu 数据(BIND_MARKET 时由 idList 收敛为绑定市场商品)
        Page<GoodsRelationListVO> spuPage = queryAllPlatformGoods(spuQuery);

        // 批量回填选品标记
        fillChoose(spuPage.getRecords(), channelId);
        // 批量回填销量(平台口径, 与渠道商无关)
        fillSellNum(spuPage.getRecords());
        return spuPage;
    }

    /**
     * 回填选品列表销量
     *
     * <p>销量事实由外部能力模块(商品销量提供方)承载, 本域按"本页商品"一次批量取数: 平台口径不区分售卖主体。
     * 未装配实现或取数异常时保持原值(不伪装成 0), 只有确实无成交才落 0</p>
     *
     * @param voList 当前页选品列表
     */
    private void fillSellNum(List<GoodsRelationListVO> voList) {
        if (CollUtil.isEmpty(voList)) {
            return;
        }
        GoodsSalesProvider provider = goodsSalesProvider.getIfAvailable();
        if (provider == null) {
            log.warn("[market][selection] 商品销量提供方未装配, 跳过选品列表销量回填");
            return;
        }
        List<Long> spuIds = voList.stream()
                .map(GoodsRelationListVO::getGoodsId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(spuIds)) {
            return;
        }
        Map<Long, Integer> sellNumMap;
        try {
            sellNumMap = provider.queryGoodsSales(spuIds);
        } catch (Exception e) {
            log.error("[market][selection] 选品列表销量取数失败, 保持原值: spuCount={}", spuIds.size(), e);
            return;
        }
        if (sellNumMap == null) {
            return;
        }
        voList.forEach(vo -> {
            if (vo.getGoodsId() != null) {
                vo.setSellNum(sellNumMap.getOrDefault(vo.getGoodsId(), 0));
            }
        });
    }

    /**
     * 全平台商品：通过 facade 获取全部 spu 数据
     *
     * <p>查询条件由调用方构建(含 palletScope 范围收敛), 此处仅追加在售状态过滤</p>
     *
     * @param spuQuery SPU 查询条件
     */
    private Page<GoodsRelationListVO> queryAllPlatformGoods(SpuQuery spuQuery) {
        spuQuery.setState(SpuEnum.State.SALE);
        Page<ApiSpuVO> spuPage = goodsApi.spuPage(spuQuery);

        // 转换为 GoodsRelationListVO
        return TransferUtils.transferPage(spuPage, (spu)-> {
            GoodsRelationListVO vo = TransferUtils.transfer(spu, GoodsRelationListVO.class);
            vo.setGoodsId(spu.getId());
            vo.setGoodsName(spu.getName());
            vo.setGoodsPicture(spu.getImg());
            vo.setState(spu.getState());
            return vo;
        });
    }

    /**
     * 绑定的市场商品：查询绑定了什么市场，市场有什么商品，将并集的 spu id 传入 spu facade
     */
    private List<MarketGoodsRelationDTO> queryBindMarketGoods(MarketGoodsPageQuery req, Long channelId) {
        // 1. 查询渠道商绑定的市场
        BindMarketListReq bindReq = new BindMarketListReq();
        bindReq.setBindAccountId(channelId);
        List<BindMarketVO> bindMarkets = marketRepository.queryBindMarket(bindReq);

        if (CollUtil.isEmpty(bindMarkets)) {
            return new ArrayList<>();
        }

        // 2. 查询这些市场的商品，取并集的 spuId
        GoodsRelationQuery query = new GoodsRelationQuery().reset(req);
        query.setMarketIdList(bindMarkets.stream().map(BindMarketVO::getMarketId).toList());
        return goodsRelationRepository.queryGoodsRelationPage(query).getRecords();
    }

    /**
     * 批量回填选品标记
     *
     * <p>choose 取自铺货表: 该渠道商下存在该商品(spuId)的铺货记录即视为已选品,
     * 一次批量查询后内存匹配, 避免逐条查询。</p>
     *
     * @param voList    商品列表
     * @param channelId 渠道商账号ID
     */
    private void fillChoose(List<GoodsRelationListVO> voList, Long channelId) {
        if (CollUtil.isEmpty(voList)) {
            return;
        }
        List<Long> goodsIds = voList.stream().map(GoodsRelationListVO::getGoodsId).toList();
        Set<Long> existGoodsIds = new HashSet<>(
                storeGoodsApi.queryChannelExistGoodsIds(channelId, goodsIds));
        voList.forEach(vo -> vo.setChoose(existGoodsIds.contains(vo.getGoodsId())));
    }

    @Override
    public Page<GoodsRelationListVO> queryClientBindMarketGoodsRelationList(GoodsListPageQuery req) {
        return goodsRelationRepository.queryClientBindMarketGoodsRelationList(req);
    }

    @Override
    public Page<GoodsRelationListVO> platformQueryMarketNotAddGoodsList(PlatformQueryMarketNotAddGoodsReq req) {
        return goodsRelationRepository.platformQueryMarketNotAddGoodsList(req);
    }

    @Override
    public Page<GoodsRelationListVO> channelMarketNotSelectedGoodsList(PlatformQueryMarketNotAddGoodsReq req) {
        return goodsRelationRepository.channelMarketNotSelectedGoodsList(req);
    }

    @Override
    public void channelCancelSelected(Long id) {
        Long channelId = SecurityUtils.getAccountId();
        // 前端传铺货记录主键, 先定位 goods_id, 再按 goods_id + channel_id 删除全部(SPU+SKU)铺货记录
        Long goodsId = storeGoodsApi.queryGoodsIdById(id, channelId);
        if (goodsId == null) {
            return;
        }
        storeGoodsApi.cancelSelected(goodsId, channelId);
    }

    @Override
    public Page<ApiChannelSpuRelationVO> channelSpuRelationList(GoodsListPageQuery query) {
        return goodsRelationRepository.channelSpuRelationList(query);
    }

    @Override
    public void updateMarketGoodsLabel(Long accountId, Long goodsId, String label) {
        // 整合后 MARKET_GOODS 行为市场×商品粒度, 无渠道维度, 不按 accountId 过滤
        GoodsRelationQuery query = new GoodsRelationQuery();
        query.setGoodsId(goodsId);
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        List<MarketGoodsRelationDTO> list = queryGoodsRelationListByDTO(query);

        list.forEach(relation -> {
            MarketRelationExpand expand = new MarketRelationExpand();
            expand.setLabel(label);
            goodsRelationRepository.updateMarketGoodsLabel(relation.getId(), expand);
        });
    }

    @Override
    public List<Long> channelIdListBySpuId(Long spuId) {
        return goodsRelationRepository.channelIdListBySpuId(spuId);
    }

    @Override
    public ChannelSelectionScopeDTO filterSelectionScope(Long channelId, List<Long> spuIds) {
        ChannelSelectionScopeDTO dto = new ChannelSelectionScopeDTO();
        // 范围口径与 channelQuerySelectGoodsList 一致: 财务配置 palletScope, null 默认全平台
        ChannelEnum.PalletScope palletScope = financeApi.getPalletScope(channelId);
        dto.setPalletScope(palletScope != null ? palletScope : ChannelEnum.PalletScope.ALL_PLATFORM);
        // 全平台 = 候选全部可选; 绑定市场 = 只判定候选这批商品是否落在绑定市场内
        if (dto.getPalletScope() == ChannelEnum.PalletScope.BIND_MARKET) {
            dto.setSpuIds(goodsRelationRepository.channelSelectableSpuIds(channelId, spuIds));
        } else {
            dto.setSpuIds(spuIds != null ? spuIds : List.of());
        }
        return dto;
    }

    @Override
    public GoodsDistributionDTO queryGoodsDistribution(Long channelId, Long spuId) {
        if (channelId == null || spuId == null) {
            return null;
        }
        ChannelSelectionScopeDTO scope = filterSelectionScope(channelId, List.of(spuId));
        if (scope.getPalletScope() == ChannelEnum.PalletScope.BIND_MARKET
                && CollUtil.isEmpty(scope.getSpuIds())) {
            return null;
        }

        List<ApiSpuVO> spus = goodsApi.spuListByIds(List.of(spuId));
        ApiSpuVO spu = CollUtil.getFirst(spus);
        if (spu == null) {
            return null;
        }

        GoodsRelationQuery relationQuery = new GoodsRelationQuery();
        relationQuery.setGoodsId(spuId);
        relationQuery.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        if (scope.getPalletScope() == ChannelEnum.PalletScope.BIND_MARKET) {
            BindMarketListReq bindReq = new BindMarketListReq();
            bindReq.setBindAccountId(channelId);
            List<Long> boundMarketIds = marketRepository.queryBindMarket(bindReq).stream()
                    .map(BindMarketVO::getMarketId)
                    .filter(Objects::nonNull)
                    .toList();
            if (CollUtil.isEmpty(boundMarketIds)) {
                return null;
            }
            relationQuery.setMarketIdList(boundMarketIds);
        }
        List<MarketGoodsRelationDTO> relations = goodsRelationRepository.queryGoodsRelationListByDTO(relationQuery);
        if (CollUtil.isEmpty(relations) && scope.getPalletScope() == ChannelEnum.PalletScope.BIND_MARKET) {
            return null;
        }

        GoodsDistributionDTO result = new GoodsDistributionDTO();
        result.setPalletScope(scope.getPalletScope());
        result.setSpu(spu);
        result.setSkuList(goodsApi.skuList(spuId));
        result.setMarketId(relations.stream()
                .map(MarketGoodsRelationDTO::getMarketId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null));
        return result;
    }

}
