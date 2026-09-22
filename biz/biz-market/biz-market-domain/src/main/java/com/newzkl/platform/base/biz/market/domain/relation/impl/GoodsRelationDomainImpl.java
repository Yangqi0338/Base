package com.newzkl.platform.base.biz.market.domain.relation.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.api.FinanceApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.StoreGoodsEventApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.MarketRepository;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.biz.market.model.dto.relation.ChannelSelectionScopeDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsRelationQueryDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListPageQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.MarketGoodsPageQuery;
import com.newzkl.platform.base.biz.market.model.req.market.BindMarketListReq;
import com.newzkl.platform.base.biz.market.model.req.relation.PlatformQueryMarketNotAddGoodsReq;
import com.newzkl.platform.base.biz.market.model.req.relation.SaveGoodsRelationReq;
import com.newzkl.platform.base.biz.market.model.req.relation.UpdateGoodsRelationReq;
import com.newzkl.platform.base.biz.market.model.vo.market.BindMarketVO;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.facade.ApiChannelSpuRelationVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
import com.newzkl.platform.base.common.ddd.facade.SpuRelevancyMarketVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PalletScopeEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @author niu
 * @description: 商品关系维护接口实现
 * @date 2023/12/6 15:30
 */
@Service
@RequiredArgsConstructor
public class GoodsRelationDomainImpl implements GoodsRelationDomain {

    private final GoodsRelationRepository goodsRelationRepository;
    private final MarketRepository marketRepository;
    private final StoreGoodsRepository storeGoodsRepository;
    private final FinanceApi financeApi;
    private final GoodsApi goodsApi;
    private final StoreGoodsEventApi storeGoodsEventApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<Long> saveGoodsRelation(SaveGoodsRelationReq req) {
        List<MarketGoodsRelationDTO> marketGoodsRelations = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        req.getGoodsIds().forEach(x->{
            GoodsRelationQueryDTO query = new GoodsRelationQueryDTO();
            query.setUserId(req.getUserId());
            query.setMarketId(req.getMarketId());
            query.setRelationType(req.getRelationType());
            query.setGoodsId(x);
            if (CollUtil.isEmpty(goodsRelationRepository.queryGoodsRelationListByDTO(query))){
                MarketGoodsRelationDTO marketGoodsRelation = new MarketGoodsRelationDTO();
                marketGoodsRelation.setGoodsId(x);
                marketGoodsRelation.setMarketId(req.getMarketId());
                marketGoodsRelation.setRelationType(req.getRelationType());
                marketGoodsRelation.setUserId(req.getUserId());
                marketGoodsRelation.setCreateTime(now);
                marketGoodsRelation.setDiscountRate(req.getDiscountRate());
                marketGoodsRelation.setState(CommonEnum.YesOrNo.YES.getCode());
                if (req.getRelationType() == GoodsRelationEnum.GoodsRelation.MARKET_GOODS){
                    marketGoodsRelation.setGoodsInfo(JSONUtil.toJsonStr(req.getGoodsInfoVO()));
                }
                if(req.getRelationType() == GoodsRelationEnum.GoodsRelation.SELECT_GOODS){
                    //补充商品信息
                    GoodsRelationQueryDTO goodsRelation = new GoodsRelationQueryDTO();
                    goodsRelation.setMarketId(req.getMarketId());
                    goodsRelation.setGoodsId(x);
                    goodsRelation.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
                    List<MarketGoodsRelationDTO> dtoList = goodsRelationRepository.queryGoodsRelationListByDTO(goodsRelation);
                    if(CollectionUtil.isNotEmpty(dtoList)) {
                        marketGoodsRelation.setGoodsInfo(dtoList.get(0).getGoodsInfo());
                    }

                }
                marketGoodsRelations.add(marketGoodsRelation);
            }
        });
        if (CollectionUtil.isNotEmpty(marketGoodsRelations)){
            goodsRelationRepository.batchSaveGoodsRelation(marketGoodsRelations);
        }

        return marketGoodsRelations.stream().map(MarketGoodsRelationDTO::getGoodsId).collect(Collectors.toList());
    }

    @Override
    public Page<MarketGoodsRelationDTO> queryGoodsRelationPage(GoodsRelationQueryDTO query) {
        return goodsRelationRepository.queryGoodsRelationPage(query);
    }

    @Override
    public List<MarketGoodsRelationDTO> queryGoodsRelationListByDTO(GoodsRelationQueryDTO query) {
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
        PalletScopeEnum.Scope palletScope = financeApi.getPalletScope(channelId);

        if (PalletScopeEnum.Scope.ALL_PLATFORM == palletScope) {
            // 全平台商品：通过 facade 获取全部 spu 数据
            return queryAllPlatformGoods(req, channelId);
        } else {
            // 绑定的市场商品：查询绑定了什么市场，市场有什么商品
            return queryBindMarketGoods(req, channelId);
        }
    }

    /**
     * 全平台商品：通过 facade 获取全部 spu 数据
     */
    private Page<GoodsRelationListVO> queryAllPlatformGoods(MarketGoodsPageQuery req, Long channelId) {
        // 通过 goodsApi 查询全部 SPU
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setPageNo(req.getPageNo());
        spuQuery.setPageSize(req.getPageSize());
        spuQuery.setName(req.getGoodsName());

        List<ApiSpuVO> spuList = goodsApi.spuQuery(spuQuery);

        // 转换为 GoodsRelationListVO
        Page<GoodsRelationListVO> page = new Page<>(req.getPageNo(), req.getPageSize());
        List<GoodsRelationListVO> voList = spuList.stream().map(spu -> {
            GoodsRelationListVO vo = new GoodsRelationListVO();
            vo.setGoodsId(spu.getId());
            vo.setGoodsName(spu.getName());
            vo.setGoodsPicture(spu.getImg());
            vo.setState(spu.getState() != null ? spu.getState().getCode() : null);
            return vo;
        }).collect(Collectors.toList());

        // 批量回填选品标记
        fillChoose(voList, channelId);

        page.setRecords(voList);
        page.setTotal(spuList.size());
        return page;
    }

    /**
     * 绑定的市场商品：查询绑定了什么市场，市场有什么商品，将并集的 spu id 传入 spu facade
     */
    private Page<GoodsRelationListVO> queryBindMarketGoods(MarketGoodsPageQuery req, Long channelId) {
        // 1. 查询渠道商绑定的市场
        BindMarketListReq bindReq = new BindMarketListReq();
        bindReq.setBindAccountId(channelId);
        bindReq.setBindIdentity(AccountEnum.Identity.CHANNEL);
        List<BindMarketVO> bindMarkets = marketRepository.queryBindMarket(bindReq);

        if (CollUtil.isEmpty(bindMarkets)) {
            return new Page<>(req.getPageNo(), req.getPageSize());
        }

        // 2. 查询这些市场的商品，取并集的 spuId
        List<Long> allSpuIds = new ArrayList<>();
        for (BindMarketVO market : bindMarkets) {
            GoodsRelationQueryDTO query = new GoodsRelationQueryDTO();
            query.setMarketId(market.getMarketId());
            query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
            List<MarketGoodsRelationDTO> goodsList = goodsRelationRepository.queryGoodsRelationListByDTO(query);
            allSpuIds.addAll(goodsList.stream()
                    .map(MarketGoodsRelationDTO::getGoodsId)
                    .toList());
        }

        // 去重
        allSpuIds = allSpuIds.stream().distinct().collect(Collectors.toList());

        if (CollUtil.isEmpty(allSpuIds)) {
            return new Page<>(req.getPageNo(), req.getPageSize());
        }

        // 3. 通过 goodsApi 获取 SPU 数据
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setIdList(allSpuIds);
        spuQuery.setPageNo(req.getPageNo());
        spuQuery.setPageSize(req.getPageSize());
        spuQuery.setName(req.getGoodsName());

        List<ApiSpuVO> spuList = goodsApi.spuQuery(spuQuery);

        // 4. 组装数据
        Page<GoodsRelationListVO> page = new Page<>(req.getPageNo(), req.getPageSize());
        List<GoodsRelationListVO> voList = spuList.stream().map(spu -> {
            GoodsRelationListVO vo = new GoodsRelationListVO();
            vo.setGoodsId(spu.getId());
            vo.setGoodsName(spu.getName());
            vo.setGoodsPicture(spu.getImg());
            vo.setState(spu.getState() != null ? spu.getState().getCode() : null);
            return vo;
        }).collect(Collectors.toList());

        // 批量回填选品标记
        fillChoose(voList, channelId);

        page.setRecords(voList);
        page.setTotal(spuList.size());
        return page;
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
                storeGoodsRepository.queryChannelExistGoodsIds(channelId, goodsIds));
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
        Long goodsId = storeGoodsRepository.queryGoodsIdById(id, channelId);
        if (goodsId == null) {
            return;
        }
        storeGoodsRepository.cancelSelected(goodsId, channelId);
        // 取消选品会逻辑删除铺货记录, 通知下游刷新可见性
        storeGoodsEventApi.publishListedChange(List.of(goodsId));
    }

    @Override
    public Page<ApiChannelSpuRelationVO> channelSpuRelationList(GoodsListPageQuery query) {
        return goodsRelationRepository.channelSpuRelationList(query);
    }

    @Override
    public void updateMarketGoodsLabel(UpdateGoodsRelationReq req) {
        goodsRelationRepository.updateMarketGoodsLabel(req);
    }

    @Override
    public void updateMarketGoodsLabel(Long accountId, Long goodsId, String productLabel) {
        GoodsRelationQueryDTO query = new GoodsRelationQueryDTO();
        query.setUserId(accountId);
        query.setGoodsId(goodsId);
        query.setRelationType(GoodsRelationEnum.GoodsRelation.SELECT_GOODS);
        List<MarketGoodsRelationDTO> list = queryGoodsRelationListByDTO(query);
        if (list == null || list.isEmpty()) {
            return;
        }
        UpdateGoodsRelationReq req = new UpdateGoodsRelationReq();
        req.setId(list.get(0).getId());
        req.setGoodsInfo(productLabel);
        updateMarketGoodsLabel(req);
    }

    @Override
    public List<Long> channelIdListBySpuId(Long spuId) {
        return goodsRelationRepository.channelIdListBySpuId(spuId);
    }

    @Override
    public ChannelSelectionScopeDTO channelSelectionScope(Long channelId) {
        ChannelSelectionScopeDTO dto = new ChannelSelectionScopeDTO();
        // 范围口径与 channelQuerySelectGoodsList 一致: 财务配置 palletScope, null 默认全平台
        PalletScopeEnum.Scope scope = financeApi.getPalletScope(channelId);
        dto.setScope(scope != null ? scope : PalletScopeEnum.Scope.ALL_PLATFORM);
        // 全平台 = 商品库全量, 不附商品集; 绑定市场 = 一条 join 取可选商品并集
        if (dto.getScope() == PalletScopeEnum.Scope.BIND_MARKET) {
            dto.setSpuIds(goodsRelationRepository.channelSelectionSpuIds(channelId));
        } else {
            dto.setSpuIds(List.of());
        }
        return dto;
    }

}
