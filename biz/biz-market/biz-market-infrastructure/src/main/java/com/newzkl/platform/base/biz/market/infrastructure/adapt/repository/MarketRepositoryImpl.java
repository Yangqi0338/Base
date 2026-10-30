package com.newzkl.platform.base.biz.market.infrastructure.adapt.repository;
import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.MarketRepository;
import com.newzkl.platform.base.biz.market.infrastructure.dao.MarketRelationDAO;
import com.newzkl.platform.base.biz.market.infrastructure.dao.MarketDAO;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketRelationDO;
import com.newzkl.platform.base.biz.market.infrastructure.entity.MarketDO;
import com.newzkl.platform.base.biz.market.model.vo.relation.MarketRelationExpand;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketBindDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.GoodsRelationQuery;
import com.newzkl.platform.base.biz.market.model.query.market.AppBindMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.query.market.MarketQuery;
import com.newzkl.platform.base.biz.market.model.req.market.BindMarketListReq;
import com.newzkl.platform.base.biz.market.model.req.market.ClientBindMarketReq;
import com.newzkl.platform.base.biz.market.model.req.market.MarketUserReq;
import com.newzkl.platform.base.biz.market.model.req.market.UpdateMarketDataReq;
import com.newzkl.platform.base.biz.market.model.vo.market.*;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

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
    public Page<MarketRes> queryMarketList(MarketQuery query) {
        Page<MarketDO> page = marketDAO.selectPage(
                RepositorySupport.page(query),
                marketDAO.getLw(query)
        );
        return TransferUtils.transferPage(page, MarketRes.class);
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
        GoodsRelationQuery query = new GoodsRelationQuery();
        query.setGoodsIdList(distinctSpuIds);
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_GOODS);
        query.setIdSortEnabled(false);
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
    public MarketRes queryMarket(Long marketId) {
        return TransferUtils.transfer(
                marketDAO.selectById(marketId),
                MarketRes.class
        );
    }

    @Override
    public void saveMarket(MarketDTO marketDTO) {
        marketDAO.insert(TransferUtils.transfer(marketDTO, MarketDO::new));
    }

    @Override
    public void updateMarket(MarketDTO marketDTO) {
        marketDAO.updateById(TransferUtils.transfer(marketDTO, MarketDO::new));
    }

    @Override
    public MarketBindDTO queryAccountIsBindMarket(ClientBindMarketReq req) {
        if (req.getMarketId() == null || req.getUserId() == null) {
            return null;
        }
        GoodsRelationQuery query = new GoodsRelationQuery();
        query.setMarketId(req.getMarketId());
        query.setTargetId(req.getUserId());
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_CHANNEL);
        // 原按绑定关系查询无排序, 复用 getLw 时关闭默认 id 排序保持旧 SQL
        query.setIdSortEnabled(false);
        return marketRelationDAO.selectList(marketRelationDAO.getLw(query)).stream().findFirst()
                .map(this::bind2DTO)
                .orElse(null);
    }

    @Override
    public MarketBindDTO queryMarketBind(Long id) {
        return bind2DTO(marketRelationDAO.selectById(id));
    }

    /**
     * MarketRelationDO → MarketBindDTO (bind 已整合进 relation: targetId=渠道商id, userName 存 expand)
     */
    private MarketBindDTO bind2DTO(MarketRelationDO bind) {
        if (bind == null) {
            return null;
        }
        MarketBindDTO dto = TransferUtils.transfer(bind, MarketBindDTO::new);
        dto.setUserId(bind.getTargetId());
        dto.setBindType(AccountEnum.Identity.CHANNEL);
        dto.setUserName(bind.getExpand() == null ? null : bind.getExpand().getUserName());
        return dto;
    }

    @Override
    public void updateMarketBind(MarketBindDTO marketBindDTO) {
        MarketRelationDO bind = marketRelationDAO.selectById(marketBindDTO.getId());
        if (bind == null) {
            return;
        }
        MarketRelationExpand expand = bind.getExpand() == null ? new MarketRelationExpand() : bind.getExpand();
        if (marketBindDTO.getUserName() != null) {
            expand.setUserName(marketBindDTO.getUserName());
        }
        bind.setExpand(expand);
        marketRelationDAO.updateById(bind);
    }

    @Override
    public void createMarketBind(MarketBindDTO marketBindDTO) {
        MarketRelationDO bind = new MarketRelationDO();
        bind.setMarketId(marketBindDTO.getMarketId());
        bind.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_CHANNEL);
        bind.setTargetId(marketBindDTO.getUserId());
        if (marketBindDTO.getUserName() != null) {
            MarketRelationExpand expand = new MarketRelationExpand();
            expand.setUserName(marketBindDTO.getUserName());
            bind.setExpand(expand);
        }
        marketRelationDAO.insert(bind);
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

    @Override
    public void deBindMarket(Long id) {
        // 整合后无 state/debindTime 列: 解绑 = 删行
        marketRelationDAO.deleteById(id);
    }

    @Override
    public List<BindMarketVO> queryBindMarket(BindMarketListReq req) {
        // 1. 查询符合条件的绑定记录，获取 market_id 列表
        if (req.getBindAccountId() == null) {
            return Collections.emptyList();
        }
        GoodsRelationQuery bindQuery = new GoodsRelationQuery();
        bindQuery.setTargetId(req.getBindAccountId());
        bindQuery.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_CHANNEL);
        // 原按绑定账号查询无排序, 复用 getLw 时关闭默认 id 排序保持旧 SQL
        bindQuery.setIdSortEnabled(false);
        List<MarketRelationDO> binds = marketRelationDAO.selectList(marketRelationDAO.getLw(bindQuery));
        if (CollectionUtils.isEmpty(binds)) {
            return Collections.emptyList();
        }
        // market_id -> bind_id 映射（用于返回 id = mb.market_id）
        Map<Long, Long> marketIdToBindId = binds.stream()
                .collect(Collectors.toMap(MarketRelationDO::getMarketId, MarketRelationDO::getId, (a, b) -> a));

        // 2. 根据 market_id 查询市场信息，支持名称和分类过滤
        MarketQuery marketQuery = new MarketQuery();
        marketQuery.resetQueryList();
        marketQuery.setIdList(CollUtil.newArrayList(marketIdToBindId.keySet()));
        marketQuery.setMarketName(req.getMarketName());
        marketQuery.setCategoryId(req.getCategoryId());
        List<MarketDO> markets = marketDAO.selectList(marketDAO.getLw(marketQuery));
        if (CollectionUtils.isEmpty(markets)) {
            return Collections.emptyList();
        }

        // 3. 动态排序
        Comparator<MarketDO> comparator = null;
        if (req.getTimeSort() != null) {
            comparator = req.getTimeSort() == 1
                    ? Comparator.comparing(MarketDO::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder()))
                    : Comparator.comparing(MarketDO::getCreateTime, Comparator.nullsLast(Comparator.naturalOrder()));
        } else if (req.getNumSort() != null) {
            comparator = req.getNumSort() == 1
                    ? Comparator.comparingInt((MarketDO m) -> m.getGoodsNum() == null ? 0 : m.getGoodsNum()).reversed()
                    : Comparator.comparingInt(m -> (m.getGoodsNum() == null ? 0 : m.getGoodsNum()));
        } else {
            // 默认按创建时间降序
            comparator = Comparator.comparing(MarketDO::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder()));
        }
        markets.sort(comparator);

        // 4. 转换为 VO
        return markets.stream().map(m -> {
            BindMarketVO vo = new BindMarketVO();
            vo.setId(marketIdToBindId.get(m.getId()));
            vo.setMarketId(m.getId());
            vo.setMarketName(m.getMarketName());
            vo.setMarketLogo(m.getMarketLogo());
            vo.setMarketDesc(m.getMarketDesc());
            vo.setGoodsNum(m.getGoodsNum());
            vo.setSubBindNum(m.getSubBindNum());
            vo.setMarketType(m.getMarketType() == null ? null : m.getMarketType().getCode());
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public List<MarketUserVO> queryMarketUser(MarketUserReq req) {
        if (req.getMarketId() == null) {
            return Collections.emptyList();
        }
        GoodsRelationQuery query = new GoodsRelationQuery();
        query.setMarketId(req.getMarketId());
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_CHANNEL);
        query.setTargetIdList(req.getUserIds());
        // 与原 getLwByMarketUser 一致: 默认 id 降序
        return marketRelationDAO.selectList(marketRelationDAO.getLw(query)).stream().map(bind -> {
            MarketUserVO vo = new MarketUserVO();
            vo.setId(bind.getId());
            vo.setClientId(bind.getTargetId());
            vo.setUserName(bind.getExpand() == null ? null : bind.getExpand().getUserName());
            vo.setBindTime(bind.getCreateTime());
            return vo;
        }).collect(Collectors.toList());
    }

}
