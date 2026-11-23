package com.newzkl.platform.base.biz.market.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.market.infrastructure.dao.MarketRelationDAO;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketRelationDO;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsRelationQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListQuery;
import com.newzkl.platform.base.biz.market.model.query.relation.SupplierMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.req.relation.PlatformQueryMarketNotAddGoodsReq;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketGoodsCategoryRes;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketRelationExpand;
import com.newzkl.platform.base.biz.market.model.vo.relation.SupplierMarketGoodsRes;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ApiChannelSpuRelationVO;
import com.newzkl.platform.base.common.ddd.facade.SpuRelevancyMarketVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * {@code GoodsRelationRepository} 实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class GoodsRelationRepositoryImpl extends RepositorySupport implements GoodsRelationRepository {

    private final MarketRelationDAO marketRelationDAO;

    @Override
    public List<Long> channelSelectableSpuIds(Long channelId, List<Long> spuIds) {
        if (channelId == null || CollectionUtils.isEmpty(spuIds)) {
            return new ArrayList<>();
        }
        return marketRelationDAO.channelSelectableSpuIds(channelId, spuIds);
    }

    @Override
    public Page<MarketGoodsRelationDTO> queryGoodsRelationPage(GoodsRelationQuery query) {
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        Page<MarketRelationDO> page = marketRelationDAO.selectPage(
                RepositorySupport.page(query),
                marketRelationDAO.getLw(query)
        );

        return TransferUtils.transferPage(page, MarketGoodsRelationDTO.class);
    }

    @Override
    public List<MarketGoodsRelationDTO> queryGoodsRelationListByDTO(GoodsRelationQuery query) {
        // 本方法契约是不分页查询: GoodsRelationQueryDTO 继承 PageQuery 后默认 pageNo=0/pageSize=0,
        // 未传分页参数时会被分页侧拼成 LIMIT 0 查不到数据, 故强制置为不分页
        query.setNonPaged(true);
        return TransferUtils.transfers(marketRelationDAO.selectList(marketRelationDAO.getLw(query)), MarketGoodsRelationDTO.class,
                (source, target) -> target.setGoodsId(source.getTargetId()));
    }

    /**
     * 反查订阅指定 SPU 的渠道商账户ID列表
     *
     * @param spuId SPU 主键
     * @return 渠道商账户ID列表 无订阅返回空列表
     */
    @Override
    public List<Long> channelIdListBySpuId(Long spuId) {
        if (spuId == null) {
            return new ArrayList<>();
        }
        GoodsRelationQuery targetQuery = new GoodsRelationQuery();
        targetQuery.setTargetId(spuId);
        targetQuery.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        List<MarketRelationDO> relations = marketRelationDAO.selectList(marketRelationDAO.getLw(targetQuery));
        List<Long> marketIdList = relations.stream()
                .map(MarketRelationDO::getMarketId)
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(marketIdList)) {
            return new ArrayList<>();
        }
        GoodsRelationQuery marketQuery = new GoodsRelationQuery();
        marketQuery.setMarketIdList(marketIdList);
        marketQuery.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_CHANNEL);
        List<MarketRelationDO> binds = marketRelationDAO.selectList(marketRelationDAO.getLw(marketQuery));
        return binds.stream()
                .map(MarketRelationDO::getTargetId)
                .filter(targetId -> targetId != null && targetId > 0)
                .distinct()
                .collect(Collectors.toList());
    }

    @Override
    public void batchSaveGoodsRelation(List<MarketGoodsRelationDTO> marketGoodsRelations) {
        List<MarketRelationDO> relationList = TransferUtils.transfers(marketGoodsRelations, MarketRelationDO.class,
                (s, t) -> {
                    t.setTargetId(s.getGoodsId());
                });
        marketRelationDAO.insert(relationList);
    }

    @Override
    public Page<GoodsRelationListVO> queryGoodsRelationList(GoodsListQuery req) {
        return marketRelationDAO.queryGoodsRelationList(RepositorySupport.page(req), req);
    }

    /**
     * 查询供应商绑定市场的商品
     *
     * @param supplierId 供应商账号 ID
     * @param query 商品筛选、排序与分页条件
     * @return 去重后的商品分页
     */
    @Override
    public Page<SupplierMarketGoodsRes> supplierMarketGoods(Long supplierId, SupplierMarketGoodsQuery query) {
        return marketRelationDAO.supplierMarketGoods(new Page<>(query.getPageNo(), query.getPageSize()),
                supplierId, query);
    }

    /**
     * 查询市场商品分类
     *
     * @param marketId 市场 ID
     * @return 市场关联的商品分类
     */
    @Override
    public List<MarketGoodsCategoryRes> marketGoodsCategories(Long marketId) {
        return marketRelationDAO.marketGoodsCategories(marketId, GoodsRelationEnum.GoodsRelation.MARKET_SPU_CATEGORY.getCode());
    }

    /**
     * 查询市场商品所属分类 ID
     *
     * @param marketId 市场 ID
     * @return 去重后的分类 ID 列表
     */
    @Override
    public List<Long> representedCategoryIds(Long marketId) {
        return marketRelationDAO.representedCategoryIds(marketId);
    }

    /**
     * 移除指定市场关系
     *
     * @param marketId 市场 ID
     * @param type 市场关系类型
     * @param targetIds 关联对象 ID 列表
     * @return 移除的市场关系数量
     */
    @Override
    public int removeMarketRelations(Long marketId, GoodsRelationEnum.GoodsRelation type, List<Long> targetIds) {
        if (targetIds.isEmpty()) {
            return 0;
        }
        return marketRelationDAO.delete(Wrappers.<MarketRelationDO>lambdaQuery()
                .eq(MarketRelationDO::getMarketId, marketId)
                .eq(MarketRelationDO::getRelationType, type)
                .in(MarketRelationDO::getTargetId, targetIds));
    }
}
