package com.newzkl.platform.base.biz.market.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.application.service.MarketGoodsService;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.domain.relation.GoodsRelationDomain;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.query.relation.SupplierMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.req.market.UpdateMarketDataReq;
import com.newzkl.platform.base.biz.market.model.req.relation.SaveGoodsRelationReq;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketGoodsCategoryRes;
import com.newzkl.platform.base.biz.market.model.vo.relation.SupplierMarketGoodsRes;
import com.newzkl.platform.base.common.core.mq.model.port.MarketCatalogNotifyApi;
import com.newzkl.platform.base.common.core.redis.aspect.DistributedLock;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 市场商品应用服务实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class MarketGoodsServiceImpl implements MarketGoodsService {

    private final GoodsRelationDomain goodsRelationDomain;
    private final MarketDomain marketDomain;
    private final GoodsRelationRepository relationRepository;
    private final GoodsApi goodsApi;
    private final MarketCatalogNotifyApi catalogNotifyApi;

    /**
     * 市场添加商品（平台侧）
     *
     * <p>已关联商品不会重复添加</p>
     *
     * @param req 保存商品关系请求
     */
    @Override
    @DistributedLock(key = "'market:goods:' + #req.marketId", waitTime = 10, leaseTime = 30)
    @Transactional(rollbackFor = Exception.class)
    public void saveMarketGoodsRelation(SaveGoodsRelationReq req) {
        req.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        // 只按本次真正加入成功的商品累加市场商品数: 关系已存在被去重的不计数
        List<Long> savedGoodsIds = goodsRelationDomain.saveGoodsRelation(req);
        if (CollUtil.isEmpty(savedGoodsIds)) {
            return;
        }
        marketDomain.alterMarketData(UpdateMarketDataReq.buildUpdateMarketDataReq(
                req.getMarketId(), MarketEnum.NumType.GOODS_NUM, savedGoodsIds.size()));
        syncMarketCategories(req.getMarketId());
        catalogNotifyApi.goodsChanged(req.getMarketId(), savedGoodsIds, List.of());
    }

    /**
     * 查询当前供应商绑定市场的商品
     *
     * @param query 商品筛选、排序与分页条件
     * @return 商品分页
     */
    @Override
    public Page<SupplierMarketGoodsRes> supplierMarketGoods(SupplierMarketGoodsQuery query) {
        Page<SupplierMarketGoodsRes> page = relationRepository.supplierMarketGoods(query.getCategoryId(), query);
        List<Long> templateIds = page.getRecords().stream().map(SupplierMarketGoodsRes::getFreightTemplateId)
                .filter(Objects::nonNull).distinct().toList();
        if (!templateIds.isEmpty()) {
            Map<Long, FreightTemplateInfo> templates = goodsApi.freightTemplates(templateIds);
            page.getRecords().stream().filter(row -> row.getFreightTemplateId() != null)
                    .forEach(row -> row.setFreightTemplate(templates.get(row.getFreightTemplateId())));
        }
        return page;
    }

    /**
     * 查询当前供应商绑定市场的商品分类
     *
     * @param supplierId 供应商账号 ID
     * @return 去重后的商品分类
     */
    @Override
    public List<MarketGoodsCategoryRes> marketGoodsCategories(Long supplierId) {
        MarketRelationQuery marketRelationQuery = new MarketRelationQuery();
        marketRelationQuery.setTargetId(supplierId);
        marketRelationQuery.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_SUPPLIER);
        List<MarketGoodsRelationDTO> goodsRelationDTOS = relationRepository.queryGoodsRelationListByDTO(marketRelationQuery);
        List<Long> marketIdList = goodsRelationDTOS.stream().map(MarketGoodsRelationDTO::getMarketId).distinct().toList();
        return relationRepository.marketGoodsCategories(marketIdList);
    }

    // 保留仍有市场商品的分类关系
    private void syncMarketCategories(Long marketId) {
        GoodsRelationEnum.GoodsRelation categoryType = GoodsRelationEnum.GoodsRelation.MARKET_SPU_CATEGORY;
        MarketRelationQuery query = new MarketRelationQuery();
        query.setMarketId(marketId);
        query.setRelationType(categoryType);
        Set<Long> existing = relationRepository.queryGoodsRelationListByDTO(query).stream()
                .map(MarketGoodsRelationDTO::getGoodsId).collect(Collectors.toSet());
        Set<Long> represented = Set.copyOf(relationRepository.representedCategoryIds(marketId));
        List<Long> stale = existing.stream().filter(id -> !represented.contains(id)).toList();
        if (!stale.isEmpty()) {
            relationRepository.removeMarketRelations(marketId, categoryType, stale);
        }
        List<MarketGoodsRelationDTO> missing = represented.stream().filter(id -> !existing.contains(id)).map(id -> {
            MarketGoodsRelationDTO category = new MarketGoodsRelationDTO();
            category.setMarketId(marketId);
            category.setGoodsId(id);
            category.setRelationType(categoryType);
            return category;
        }).toList();
        if (!missing.isEmpty()) {
            relationRepository.batchSaveGoodsRelation(missing);
        }
    }
}
