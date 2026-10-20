package com.newzkl.platform.base.biz.market.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.market.infrastructure.dao.MarketRelationDAO;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketRelationDO;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsRelationQuery;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketGoodsRelationDTO;
import com.newzkl.platform.base.biz.market.model.query.relation.GoodsListPageQuery;
import com.newzkl.platform.base.biz.market.model.req.relation.PlatformQueryMarketNotAddGoodsReq;
import com.newzkl.platform.base.biz.market.model.vo.relation.GoodsRelationListVO;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketRelationExpand;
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
 * <p>照 {@code MarketRepositoryImpl} 风格: 单表读写用 MyBatis-Plus 条件组装,
 * 跨表(market_relation JOIN 商品表)的查询委派给 {@code MarketRelationDAO}
 * 已声明的同签名自定义方法。</p>
 *
 * <p>说明: 委派给 DAO 自定义方法的分页查询依赖 MyBatis 语句绑定, 未绑定时由 MyBatis
 * 抛 Invalid bound statement, 不会静默成功。</p>
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class GoodsRelationRepositoryImpl extends RepositorySupport implements GoodsRelationRepository {

    private final MarketRelationDAO marketRelationDAO;

    @Override
    public List<SpuRelevancyMarketVO> getSpuRelevancyMarketNum(List<Long> spuIdList) {
        if (CollectionUtils.isEmpty(spuIdList)) {
            return new ArrayList<>();
        }
        return marketRelationDAO.getSpuRelevancyMarketNum(spuIdList);
    }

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
        return TransferUtils.transfers(marketRelationDAO.selectList(marketRelationDAO.getLw(query)), MarketGoodsRelationDTO.class);
    }

    /**
     * 反查订阅指定 SPU 的渠道商账户ID列表
     *
     * <p>整合后单表: MARKET_GOODS 行取 market_id, 再查同表 MARKET_CHANNEL 行
     * (relation_type=1, target_id=渠道商id)。SELECT_GOODS 选品路径已消亡
     * (渠道选品语义由 store_goods 铺货表承载)</p>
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
        // 原按 targetId 查询无排序, 复用 getLw 时关闭默认 id 排序保持旧 SQL
        targetQuery.setIdSortEnabled(false);
        List<MarketRelationDO> relations = marketRelationDAO.selectList(marketRelationDAO.getLw(targetQuery));
        List<Long> marketIdList = relations.stream()
                .map(MarketRelationDO::getMarketId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(marketIdList)) {
            return new ArrayList<>();
        }
        GoodsRelationQuery marketQuery = new GoodsRelationQuery();
        marketQuery.setMarketIdList(marketIdList);
        marketQuery.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_CHANNEL);
        // 原按 marketIdList 查询无排序, 复用 getLw 时关闭默认 id 排序保持旧 SQL
        marketQuery.setIdSortEnabled(false);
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
    public Page<GoodsRelationListVO> queryGoodsRelationList(GoodsListPageQuery req) {
        return marketRelationDAO.queryGoodsRelationList(RepositorySupport.page(req), req);
    }

    @Override
    public Page<GoodsRelationListVO> queryClientBindMarketGoodsRelationList(GoodsListPageQuery req) {
        return marketRelationDAO.queryClientBindMarketGoodsRelationList(RepositorySupport.page(req), req);
    }

    @Override
    public Page<GoodsRelationListVO> platformQueryMarketNotAddGoodsList(PlatformQueryMarketNotAddGoodsReq req) {
        return marketRelationDAO.platformQueryMarketNotAddGoodsList(RepositorySupport.page(req), req);
    }

    @Override
    public Page<GoodsRelationListVO> channelMarketNotSelectedGoodsList(PlatformQueryMarketNotAddGoodsReq req) {
        return marketRelationDAO.channelMarketNotSelectedGoodsList(RepositorySupport.page(req), req);
    }

    @Override
    public Page<ApiChannelSpuRelationVO> channelSpuRelationList(GoodsListPageQuery query) {
        return marketRelationDAO.channelSpuRelationList(RepositorySupport.page(query), query);
    }

    @Override
    public void updateMarketGoodsLabel(Long id, MarketRelationExpand expand) {
        // expand 是对象型 JSON 列: updateById 整列覆盖, 先读旧值再合并 (R39)
        MarketRelationDO bind = marketRelationDAO.selectById(id);
        MarketRelationExpand merged = bind == null || bind.getExpand() == null ? new MarketRelationExpand() : bind.getExpand();
        if (expand != null) {
            TransferUtils.transfer(expand, merged, cn.hutool.core.bean.copier.CopyOptions.create().setIgnoreNullValue(true));
        }
        MarketRelationDO relationDO = new MarketRelationDO();
        relationDO.setId(id);
        relationDO.setExpand(merged);
        marketRelationDAO.updateById(relationDO);
    }
}
