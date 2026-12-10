package com.newzkl.platform.base.biz.market.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.MarketRepository;
import com.newzkl.platform.base.biz.market.infrastructure.dao.MarketDAO;
import com.newzkl.platform.base.biz.market.infrastructure.dao.MarketRelationDAO;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketDO;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketRelationDO;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketChannelRelationDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery;
import com.newzkl.platform.base.biz.market.model.query.market.AppBindMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.query.market.MarketQuery;
import com.newzkl.platform.base.biz.market.model.req.market.ClientBindMarketReq;
import com.newzkl.platform.base.biz.market.model.req.market.UpdateMarketDataReq;
import com.newzkl.platform.base.biz.market.model.vo.market.BindMarketGoodsRes;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketRelationExpand;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 市场仓储实现: 单表进出 DTO, 不做跨表聚合与对外视图组装
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class MarketRepositoryImpl extends RepositorySupport implements MarketRepository {

    private final MarketRelationDAO marketRelationDAO;
    private final MarketDAO marketDAO;

    @Override
    public Page<BindMarketGoodsRes> queryMarketGoods(AppBindMarketGoodsQuery query) {
        return marketRelationDAO.queryMarketGoods(RepositorySupport.page(query), query);
    }

    @Override
    public Page<MarketDTO> queryMarketList(MarketQuery query) {
        Page<MarketDO> page = marketDAO.selectPage(
                RepositorySupport.page(query),
                marketDAO.getLw(query)
        );
        return TransferUtils.transferPage(page, MarketDTO.class);
    }

    @Override
    public Map<Long, List<Long>> marketIdsBySpuIds(Collection<Long> spuIds) {
        if (CollUtil.isEmpty(spuIds)) {
            return Collections.emptyMap();
        }
        List<Long> distinctSpuIds = spuIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(distinctSpuIds)) {
            return Collections.emptyMap();
        }
        MarketRelationQuery query = new MarketRelationQuery();
        query.setGoodsIdList(distinctSpuIds);
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        List<MarketRelationDO> relations = marketRelationDAO.selectList(marketRelationDAO.getLw(query));
        if (CollUtil.isEmpty(relations)) {
            return Collections.emptyMap();
        }
        return relations.stream()
                .filter(relation -> relation.getTargetId() != null && relation.getMarketId() != null)
                .collect(Collectors.groupingBy(MarketRelationDO::getTargetId,
                        Collectors.collectingAndThen(
                                Collectors.mapping(MarketRelationDO::getMarketId, Collectors.toSet()),
                                ArrayList::new)));
    }

    @Override
    public MarketDTO queryMarket(Long marketId) {
        MarketDO marketDO = marketDAO.selectById(marketId);
        if (marketDO == null || MarketEnum.MarketTypeEnum.EXCLUSIVE == marketDO.getMarketType()) {
            return null;
        }
        return TransferUtils.transfer(marketDO, MarketDTO.class);
    }

    @Override
    public void saveMarket(MarketDTO marketDTO) {
        MarketDO marketDO = TransferUtils.transfer(marketDTO, MarketDO::new);
        marketDAO.insert(marketDO);
        marketDTO.setId(marketDO.getId());
    }

    @Override
    public void updateMarket(MarketDTO marketDTO) {
        marketDAO.updateById(TransferUtils.transfer(marketDTO, MarketDO::new));
    }

    @Override
    public List<MarketChannelRelationDTO> bindList(MarketRelationQuery query) {
        return marketRelationDAO.selectList(marketRelationDAO.getLw(query)).stream()
                .map(this::bind2DTO)
                .collect(Collectors.toList());
    }

    @Override
    public MarketChannelRelationDTO queryAccountIsBindMarket(ClientBindMarketReq req) {
        if (req.getMarketId() == null || req.getUserId() == null) {
            return null;
        }
        MarketRelationQuery query = new MarketRelationQuery();
        query.setMarketId(req.getMarketId());
        query.setTargetId(req.getUserId());
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_CHANNEL);
        return bind2DTO(getOne(marketRelationDAO, marketRelationDAO.getLw(query)));
    }

    @Override
    public MarketChannelRelationDTO queryMarketBind(Long id) {
        return bind2DTO(marketRelationDAO.selectById(id));
    }

    /**
     * MarketRelationDO → MarketBindDTO (bind 已整合进 relation: targetId=渠道商id, userName 存 expand)
     */
    private MarketChannelRelationDTO bind2DTO(MarketRelationDO bind) {
        if (bind == null) {
            return null;
        }
        MarketChannelRelationDTO dto = TransferUtils.transfer(bind, MarketChannelRelationDTO::new);
        dto.setUserId(bind.getTargetId());
        dto.setUserName(bind.getExpand() == null ? null : bind.getExpand().getUserName());
        return dto;
    }

    @Override
    public void updateMarketBind(MarketChannelRelationDTO marketChannelRelationDTO) {
        if (marketChannelRelationDTO.getId() == null || marketChannelRelationDTO.getUserName() == null) {
            return;
        }
        // expand 为 JSON 列, 未提交 key 由 JSON_MERGE_PATCH 拦截器保留, 无须先查详情
        MarketRelationExpand expand = new MarketRelationExpand();
        expand.setUserName(marketChannelRelationDTO.getUserName());
        MarketRelationDO patch = new MarketRelationDO();
        patch.setId(marketChannelRelationDTO.getId());
        patch.setExpand(expand);
        marketRelationDAO.updateById(patch);
    }

    @Override
    public void createMarketBind(MarketChannelRelationDTO marketChannelRelationDTO) {
        MarketRelationDO bind = new MarketRelationDO();
        bind.setMarketId(marketChannelRelationDTO.getMarketId());
        bind.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_CHANNEL);
        bind.setTargetId(marketChannelRelationDTO.getUserId());
        if (marketChannelRelationDTO.getUserName() != null) {
            MarketRelationExpand expand = new MarketRelationExpand();
            expand.setUserName(marketChannelRelationDTO.getUserName());
            bind.setExpand(expand);
        }
        marketRelationDAO.insert(bind);
    }

    @Override
    public void createMarketSupplier(MarketChannelRelationDTO relation) {
        MarketRelationDO bind = new MarketRelationDO();
        bind.setMarketId(relation.getMarketId());
        bind.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_SUPPLIER);
        bind.setTargetId(relation.getUserId());
        if (relation.getUserName() != null) {
            MarketRelationExpand expand = new MarketRelationExpand();
            expand.setUserName(relation.getUserName());
            bind.setExpand(expand);
        }
        marketRelationDAO.insert(bind);
    }

    @Override
    public Long queryExclusiveMarketIdByTenantId(Long tenantId) {
        if (tenantId == null) {
            return null;
        }
        MarketDO marketDO = marketDAO.selectOne(Wrappers.<MarketDO>lambdaQuery()
//                .eq(MarketDO::getTenantId, tenantId)
                .eq(MarketDO::getMarketType, MarketEnum.MarketTypeEnum.EXCLUSIVE)
                .last("LIMIT 1"));
        return marketDO == null ? null : marketDO.getId();
    }

    @Override
    public boolean existsMarketGoods(Long marketId, Long spuId) {
        if (marketId == null || spuId == null) {
            return false;
        }
        return marketRelationDAO.selectCount(Wrappers.<MarketRelationDO>lambdaQuery()
                .eq(MarketRelationDO::getMarketId, marketId)
                .eq(MarketRelationDO::getTargetId, spuId)
                .eq(MarketRelationDO::getRelationType, GoodsRelationEnum.GoodsRelation.MARKET_GOODS)) > 0;
    }

    @Override
    public void createMarketGoods(Long marketId, Long spuId) {
        MarketRelationDO relation = new MarketRelationDO();
        relation.setMarketId(marketId);
        relation.setTargetId(spuId);
        relation.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        marketRelationDAO.insert(relation);
    }

    @Override
    public void removeMarketSuppliers(Long marketId, List<Long> supplierIds) {
        if (marketId == null || CollUtil.isEmpty(supplierIds)) {
            return;
        }
        marketRelationDAO.delete(Wrappers.lambdaQuery(MarketRelationDO.class)
                .eq(MarketRelationDO::getMarketId, marketId)
                .eq(MarketRelationDO::getRelationType, GoodsRelationEnum.GoodsRelation.MARKET_SUPPLIER)
                .in(MarketRelationDO::getTargetId, supplierIds));
    }

    @Override
    public void alterMarketData(UpdateMarketDataReq req) {
        if (req.getMarketId() == null) {
            return;
        }
        MarketEnum.NumType type = req.getType();
        Integer alterNum = req.getAlterNum();
        MarketQuery marketQuery = new MarketQuery();
        marketQuery.setId(req.getMarketId());
        marketDAO.update(null,
                marketDAO.getLw(marketQuery).toUpdate()
                        // IFNULL 自愈存量 NULL 行: NULL + n 在 MySQL 中仍为 NULL, 会表现为计数不累加
                        .setSql(type == MarketEnum.NumType.SUB_BIND_NUM, "sub_bind_num = IFNULL(sub_bind_num, 0) + " + alterNum)
                        .setSql(type == MarketEnum.NumType.SELL_NUM, "sell_num = IFNULL(sell_num, 0) + " + alterNum)
                        .setSql(type == MarketEnum.NumType.SELL_AMOUNT, "sell_amount = IFNULL(sell_amount, 0) + " + alterNum)
                        .setSql(type == MarketEnum.NumType.GOODS_NUM, "goods_num = IFNULL(goods_num, 0) + " + alterNum)
        );
    }

}
