package com.newzkl.platform.base.biz.market.domain.relation.impl;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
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
import com.newzkl.platform.base.biz.market.facade.AuthorizedMarketPolicy;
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
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.ddd.model.auth.TenantChannelPolicy;
import org.springframework.beans.factory.annotation.Autowired;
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
    private TenantChannelPolicy tenantChannelPolicy;
    private AuthorizedMarketPolicy authorizedMarketPolicy;

    @Autowired(required = false)
    void setTenantChannelPolicy(TenantChannelPolicy tenantChannelPolicy) {
        this.tenantChannelPolicy = tenantChannelPolicy;
    }

    private boolean isTenantChannel(Long channelId) {
        return tenantChannelPolicy != null && tenantChannelPolicy.isTenantChannel(channelId);
    }

    @Autowired(required = false)
    void setAuthorizedMarketPolicy(AuthorizedMarketPolicy authorizedMarketPolicy) {
        this.authorizedMarketPolicy = authorizedMarketPolicy;
    }

    private void validateAdmission(Long marketId, List<Long> goodsIds) {
        var type = marketDomain.queryMarket(marketId).getMarketType();
        if (type == MarketEnum.MarketTypeEnum.AUTHORIZED) {
            if (authorizedMarketPolicy == null) {
                throw new BusinessException(BaseErrorCode.NO_AUTH, "当前平台不支持授权市场");
            }
            authorizedMarketPolicy.validateAdmission(goodsIds);
            return;
        }
        if (tenantChannelPolicy != null && type != MarketEnum.MarketTypeEnum.EXCLUSIVE
                && !goodsApi.platformAuditedSpuIds(goodsIds).containsAll(goodsIds)) {
            throw new BusinessException(SpuErrorCode.AUDIT_STATE);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> saveGoodsRelation(SaveGoodsRelationReq req) {
        List<MarketGoodsRelationDTO> marketGoodsRelations = new ArrayList<>();
        // 同批去重去空: 请求内重复 id 会在落库前检查中双双通过, 造成重复关系与计数虚增
        List<Long> goodsIds = req.getGoodsIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (GoodsRelationEnum.GoodsRelation.MARKET_GOODS == req.getRelationType() && !goodsIds.isEmpty()) {
            this.validateAdmission(req.getMarketId(), goodsIds);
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

        var scope = financeApi.getPalletScope(channelId);
        if (scope == null || scope.tenantOnly() || this.isTenantChannel(channelId)) {
            throw new BusinessException(BaseErrorCode.NO_AUTH);
        }
        query.setPlatformAuditFlag(tenantChannelPolicy == null ? null : CommonEnum.YesOrNo.YES);
        // 全平台直接走本地 SPU 分页。指定市场时仍须限定为本渠道的普通市场。
        if (scope == ChannelEnum.PalletScope.BIND_MARKET || query.getMarketId() != null) {
            var candidates = this.boundGoods(channelId, MarketEnum.MarketTypeEnum.GENERAL,
                    query.getMarketId(), query.getGoodIds());
            if (candidates.isEmpty()) {
                return this.emptyPage(query);
            }
            query.setGoodIds(List.copyOf(candidates.keySet()));
        }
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
        this.fillChoose(page.getRecords(), channelId);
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

    /** 候选集回筛供铺货、采购和通知复用。全平台商品允许没有市场关联。 */
    private Map<Long, Long> selectableGoods(Long channelId, ChannelEnum.PalletScope scope, List<Long> candidates) {
        Map<Long, Long> selected = new LinkedHashMap<>();
        if (CollUtil.isEmpty(candidates) || scope == null || scope.tenantOnly() != this.isTenantChannel(channelId)) {
            return selected;
        }
        if (!scope.tenantOnly()) {
            if (scope == ChannelEnum.PalletScope.ALL_PLATFORM) {
                candidates.stream().filter(Objects::nonNull).forEach(id -> selected.put(id, null));
            } else {
                selected.putAll(this.boundGoods(channelId, MarketEnum.MarketTypeEnum.GENERAL, null, candidates));
            }
            if (tenantChannelPolicy != null && !selected.isEmpty()) {
                selected.keySet().retainAll(goodsApi.platformAuditedSpuIds(List.copyOf(selected.keySet())));
            }
            return selected;
        }
        Long exclusive = marketDomain.queryExclusiveMarketId(channelId);
        if (exclusive == null) {
            return selected;
        }
        for (var row : this.goodsRelations(List.of(exclusive), candidates)) {
            selected.put(row.getGoodsId(), exclusive);
        }
        if (scope == ChannelEnum.PalletScope.BIND_ALL_MARKET) {
            var authorized = this.boundGoods(channelId, MarketEnum.MarketTypeEnum.AUTHORIZED, null, candidates);
            authorized.keySet().removeAll(selected.keySet());
            if (!authorized.isEmpty()) {
                for (Long id : goodsApi.platformAuditedSpuIds(List.copyOf(authorized.keySet()))) {
                    if (authorized.containsKey(id)) {
                        selected.put(id, authorized.get(id));
                    }
                }
            }
        }
        return selected;
    }

    private Map<Long, Long> boundGoods(Long channelId, MarketEnum.MarketTypeEnum type,
                                       Long marketId, List<Long> candidates) {
        BindMarketListReq request = new BindMarketListReq();
        request.setBindAccountId(channelId);
        List<Long> markets = marketDomain.queryBindMarket(request).stream()
                .filter(m -> m.getMarketType() == type)
                .map(BindMarketVO::getMarketId).filter(Objects::nonNull)
                .filter(id -> marketId == null || marketId.equals(id)).distinct().toList();
        Map<Long, Long> selected = new LinkedHashMap<>();
        for (var row : this.goodsRelations(markets, candidates)) {
            selected.putIfAbsent(row.getGoodsId(), row.getMarketId());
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
        if (exclusive != null && !this.goodsRelations(List.of(exclusive), List.of(goodsId)).isEmpty()) {
            throw new BusinessException(SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
        }
        storeGoodsApi.cancelSelected(goodsId, channelId);
    }

    @Override
    public List<Long> channelIdListBySpuId(Long spuId) {
        return this.notifyChannels(spuId, false);
    }

    @Override
    public List<Long> downstreamForRemoval(Long spuId) {
        return this.notifyChannels(spuId, true);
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
            if (exclusive != null && !this.goodsRelations(List.of(exclusive), ids).isEmpty()) {
                recipients.add(channelId);
            } else if (!removal && selected.contains(channelId)
                    && !this.filterSelectionScope(channelId, ids).getSpuIds().isEmpty()) {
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
        var allowed = this.selectableGoods(channelId, scope, spuIds);
        dto.setSpuIds(spuIds == null ? List.of() : spuIds.stream().filter(allowed::containsKey).distinct().toList());
        return dto;
    }

    @Override
    public GoodsDistributionDTO queryGoodsDistribution(Long channelId, Long spuId) {
        if (channelId == null || spuId == null) {
            return null;
        }
        var scope = Optional.ofNullable(financeApi.getPalletScope(channelId)).orElse(ChannelEnum.PalletScope.ALL_PLATFORM);
        var selected = this.selectableGoods(channelId, scope, List.of(spuId));
        if (!selected.containsKey(spuId)) {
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
        result.setMarketId(selected.get(spuId));
        return result;
    }
}
