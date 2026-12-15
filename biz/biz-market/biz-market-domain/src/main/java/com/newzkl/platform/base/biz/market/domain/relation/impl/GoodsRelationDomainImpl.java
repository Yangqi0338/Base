package com.newzkl.platform.base.biz.market.domain.relation.impl;

import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.api.FinanceApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.biz.market.model.dto.relation.ChannelSelectionScopeDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsDistributionDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.MarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.req.market.BindMarketListReq;
import com.newzkl.platform.base.biz.market.model.req.relation.SaveGoodsRelationReq;
import com.newzkl.platform.base.biz.market.model.vo.market.BindMarketVO;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 商品关系领域服务实现
 *
 * @author niu
 * @description: 商品关系领域服务实现
 * @date
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class GoodsRelationDomainImpl implements GoodsRelationDomain {

    private final GoodsRelationRepository goodsRelationRepository;
    private final MarketDomain marketDomain;
    private final StoreGoodsApi storeGoodsApi;
    private final FinanceApi financeApi;
    private final GoodsApi goodsApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> saveGoodsRelation(SaveGoodsRelationReq req) {
        List<MarketGoodsRelationDTO> marketGoodsRelations = new ArrayList<>();
        // 同批去重去空: 请求内重复 id 会在落库前检查中双双通过, 造成重复关系与计数虚增
        List<Long> goodsIds = req.getGoodsIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (GoodsRelationEnum.GoodsRelation.MARKET_GOODS == req.getRelationType()) {
            Set<Long> auditedIds = goodsApi.platformAuditedSpuIds(goodsIds);
            if (!auditedIds.containsAll(goodsIds)) {
                throw new BusinessException(SpuErrorCode.AUDIT_STATE);
            }
        }
        goodsIds.forEach(x -> {
            MarketRelationQuery query = new MarketRelationQuery();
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
    public List<MarketGoodsRelationDTO> queryGoodsRelationListByDTO(MarketRelationQuery query) {
        return goodsRelationRepository.queryGoodsRelationListByDTO(query);
    }

    @Override
    public Page<GoodsRelationListVO> platformQueryMarketGoodsList(GoodsListQuery req) {
        return goodsRelationRepository.queryGoodsRelationList(req);
    }


    /**
     * 渠道商选品候选列表
     *
     * @param query 选品查询入参(分页 + 名称 + 分类 + 价格区间 + 市场 + 排序方案码)
     * @return 选品候选分页
     */
    @Override
    public Page<GoodsRelationListVO> channelQuerySelectGoodsList(MarketGoodsQuery query) {
        Long channelId = SecurityUtils.getAccountId();

        Map<Long, Long> candidates = selectableGoods(channelId, financeApi.getPalletScope(channelId),
                query.getMarketId(), null);
        if (candidates.isEmpty()) {
            return emptyPage(query);
        }
        // 普通市场已按平台复审取交集，不能再用全局审核标记过滤专属商品。
        query.setPlatformAuditFlag(null);
        query.setGoodIds(List.copyOf(candidates.keySet()));
        Page<ApiSpuVO> spuPage = goodsApi.spuSalePage(query);

        // 转换为 GoodsRelationListVO
        Page<GoodsRelationListVO> page = TransferUtils.transferPage(spuPage, (spu) -> {
            GoodsRelationListVO vo = TransferUtils.transfer(spu, GoodsRelationListVO.class);
            vo.setGoodsId(spu.getId());
            vo.setGoodsName(spu.getName());
            vo.setGoodsPicture(spu.getImg());
            vo.setState(spu.getState());
            return vo;
        });
        // 批量回填选品标记
        fillChoose(page.getRecords(), channelId);
        return page;
    }

    /**
     * 构造空分页(沿用请求分页参数, 总数为 0)
     *
     * @param req 查询入参
     * @return 记录为空的分页对象
     */
    private Page<GoodsRelationListVO> emptyPage(MarketGoodsQuery req) {
        long pageNo = req.getPageNo() == null ? 1L : req.getPageNo();
        long pageSize = req.getPageSize() == null ? 10L : req.getPageSize();
        Page<GoodsRelationListVO> page = new Page<>(pageNo, pageSize);
        page.setTotal(0L);
        return page;
    }

    /** 按 SPU 返回授权市场，重叠时优先专属市场。空候选集和未指定候选集语义不同。 */
    private Map<Long, Long> selectableGoods(Long channelId, ChannelEnum.PalletScope scope,
                                             Long marketId, List<Long> candidates) {
        Map<Long, Long> selected = new LinkedHashMap<>();
        if (candidates != null && candidates.isEmpty()) {
            return selected;
        }
        Long exclusive = marketDomain.queryExclusiveMarketId(channelId);
        if (exclusive != null && (marketId == null || exclusive.equals(marketId))) {
            for (var row : goodsRelations(List.of(exclusive), candidates)) {
                selected.put(row.getGoodsId(), exclusive);
            }
        }
        if (scope != ChannelEnum.PalletScope.BIND_MARKET) {
            return selected;
        }
        BindMarketListReq request = new BindMarketListReq();
        request.setBindAccountId(channelId);
        List<Long> general = marketDomain.queryBindMarket(request).stream()
                .filter(m -> MarketEnum.MarketTypeEnum.GENERAL.getCode().equals(m.getMarketType()))
                .map(BindMarketVO::getMarketId).filter(Objects::nonNull)
                .filter(id -> marketId == null || marketId.equals(id)).distinct().toList();
        List<MarketGoodsRelationDTO> rows = goodsRelations(general, candidates);
        if (!rows.isEmpty()) {
            Set<Long> approved = goodsApi.platformAuditedSpuIds(rows.stream()
                    .map(MarketGoodsRelationDTO::getGoodsId).distinct().toList());
            for (var row : rows) {
                if (approved.contains(row.getGoodsId())) {
                    selected.putIfAbsent(row.getGoodsId(), row.getMarketId());
                }
            }
        }
        return selected;
    }

    /**
     * 批量回填选品标记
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

    private List<MarketGoodsRelationDTO> goodsRelations(List<Long> markets, List<Long> spuIds) {
        if (markets.isEmpty()) {
            return List.of();
        }
        MarketRelationQuery query = new MarketRelationQuery();
        query.setMarketIdList(markets);
        query.setGoodsIdList(spuIds);
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        return goodsRelationRepository.queryGoodsRelationListByDTO(query);
    }

    @Override
    public void channelCancelSelected(Long id) {
        Long channelId = SecurityUtils.getAccountId();
        // 前端传铺货记录主键, 先定位 goods_id, 再按 goods_id + channel_id 删除全部(SPU+SKU)铺货记录
        Long goodsId = storeGoodsApi.queryGoodsIdById(id, channelId);
        if (goodsId == null) {
            throw new BusinessException(SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
        }
        Long exclusive = marketDomain.queryExclusiveMarketId(channelId);
        if (exclusive != null && !goodsRelations(List.of(exclusive), List.of(goodsId)).isEmpty()) {
            throw new BusinessException(SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
        }
        storeGoodsApi.cancelSelected(goodsId, channelId);
    }

    @Override
    public List<Long> channelIdListBySpuId(Long spuId) {
        return notifyChannels(spuId, false);
    }

    @Override
    public List<Long> downstreamForRemoval(Long spuId) {
        return notifyChannels(spuId, true);
    }

    private List<Long> notifyChannels(Long spuId, boolean removal) {
        if (spuId == null) {
            return List.of();
        }
        Set<Long> recipients = new LinkedHashSet<>();
        List<Long> ids = List.of(spuId);
        Set<Long> selected = new LinkedHashSet<>(storeGoodsApi.selectedChannelIds(spuId));
        for (Long channelId : goodsRelationRepository.channelIdListBySpuId(spuId)) {
            Long exclusive = marketDomain.queryExclusiveMarketId(channelId);
            if (exclusive != null && !goodsRelations(List.of(exclusive), ids).isEmpty()) {
                recipients.add(channelId);
            } else if (!removal && selected.contains(channelId)
                    && !filterSelectionScope(channelId, ids).getSpuIds().isEmpty()) {
                recipients.add(channelId);
            }
        }
        if (removal) {
            recipients.addAll(selected);
        }
        return List.copyOf(recipients);
    }

    @Override
    public ChannelSelectionScopeDTO filterSelectionScope(Long channelId, List<Long> spuIds) {
        ChannelSelectionScopeDTO dto = new ChannelSelectionScopeDTO();
        var scope = Optional.ofNullable(financeApi.getPalletScope(channelId)).orElse(ChannelEnum.PalletScope.ALL_PLATFORM);
        dto.setPalletScope(scope);
        var allowed = selectableGoods(channelId, scope, null, spuIds == null ? List.of() : spuIds);
        dto.setSpuIds(spuIds == null ? List.of() : spuIds.stream().filter(allowed::containsKey).distinct().toList());
        return dto;
    }

    @Override
    public GoodsDistributionDTO queryGoodsDistribution(Long channelId, Long spuId) {
        if (channelId == null || spuId == null) {
            return null;
        }
        var scope = Optional.ofNullable(financeApi.getPalletScope(channelId)).orElse(ChannelEnum.PalletScope.ALL_PLATFORM);
        Long marketId = selectableGoods(channelId, scope, null, List.of(spuId)).get(spuId);
        if (marketId == null) {
            return null;
        }
        ApiSpuVO spu = CollUtil.getFirst(goodsApi.spuListByIds(List.of(spuId)));
        if (spu == null) {
            return null;
        }
        GoodsDistributionDTO result = new GoodsDistributionDTO();
        result.setPalletScope(scope);
        result.setSpu(spu);
        result.setSkuList(goodsApi.skuList(spuId));
        result.setMarketId(marketId);
        return result;
    }
}
