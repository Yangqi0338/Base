package com.newzkl.platform.base.biz.market.domain.market.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.MarketRepository;
import com.newzkl.platform.base.biz.market.domain.market.MarketDomain;
import com.newzkl.platform.base.biz.market.model.assembler.market.MarketAssembler;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketChannelRelationDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery;
import com.newzkl.platform.base.biz.market.model.query.market.AppBindMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.query.market.MarketQuery;
import com.newzkl.platform.base.biz.market.model.req.market.BindMarketListReq;
import com.newzkl.platform.base.biz.market.model.req.market.ClientBindMarketReq;
import com.newzkl.platform.base.biz.market.model.req.market.UpdateMarketDataReq;
import com.newzkl.platform.base.biz.market.model.vo.market.BindMarketGoodsRes;
import com.newzkl.platform.base.biz.market.model.vo.market.BindMarketVO;
import com.newzkl.platform.base.biz.market.model.vo.market.MarketRelationVO;
import com.newzkl.platform.base.biz.market.model.vo.market.MarketRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.GoodsSalesSummary;
import com.newzkl.platform.base.common.ddd.facade.MarketRpcVO;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import com.newzkl.platform.base.common.ddd.model.auth.TenantChannelPolicy;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.GoodsRelationEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.MarketEnum.MarketTypeEnum;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class MarketDomainImpl implements MarketDomain {

    private final MarketRepository marketRepository;

    /** 仅 P 侧装配，A 侧的渠道均为内部渠道。 */
    @Autowired(required = false)
    private TenantChannelPolicy tenantChannelPolicy;

    /** 市场 DTO → 对外视图装配器 */
    private final MarketAssembler marketAssembler;

    /** 商品销量提供方(公共反向扩展点): 未装配时跳过销量回填 */
    private final ObjectProvider<GoodsSalesProvider> goodsSalesProvider;

    @Override
    public Page<BindMarketGoodsRes> queryMarketGoods(AppBindMarketGoodsQuery query) {
        query.setRequirePlatformAudit(tenantChannelPolicy != null);
        return marketRepository.queryMarketGoods(query);
    }

    @Override
    public Page<MarketRes> queryMarketList(MarketQuery query) {
        Page<MarketRes> page = TransferUtils.transferPage(marketRepository.queryMarketList(query), marketAssembler::req2VO);
        this.fillSellAmount(page.getRecords());
        return page;
    }

    /**
     * 回填市场销售额
     *
     * <p>销量读本地 {@code sell_num}, 不再由 BI 覆盖; 销售额事实仍由外部能力模块承载,
     * 未装配实现或取数异常时保持原值</p>
     *
     * @param records 当前页市场
     */
    private void fillSellAmount(List<MarketRes> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        GoodsSalesProvider provider = goodsSalesProvider.getIfAvailable();
        if (provider == null) {
            log.warn("[market][market] 商品销量提供方未装配, 跳过市场销量回填");
            return;
        }
        List<Long> marketIds = records.stream()
                .map(MarketRes::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(marketIds)) {
            return;
        }
        Map<Long, GoodsSalesSummary> summaryMap;
        try {
            summaryMap = provider.queryMarketGoodsSales(marketIds);
        } catch (Exception e) {
            log.error("[market][market] 市场销量取数失败, 保持原值: marketCount={}", marketIds.size(), e);
            return;
        }
        if (summaryMap == null) {
            return;
        }
        records.forEach(record -> {
            if (record.getId() == null) {
                return;
            }
            GoodsSalesSummary summary = summaryMap.get(record.getId());
            record.setSellAmount(summary == null || summary.getSalesAmount() == null
                    ? Money.ZERO : summary.getSalesAmount());
        });
    }

    @Override
    public MarketRes queryMarket(Long marketId) {
        MarketDTO market = marketRepository.queryMarket(marketId);
        ThrowsException.isNull(market, BaseErrorCode.NODATA, "市场不存在");
        return TransferUtils.transfer(market, marketAssembler::req2VO);
    }

    @Override
    public void saveMarket(MarketDTO marketDTO) {
        ThrowsException.isNull(marketDTO, BaseErrorCode.PARAM, "市场数据不能为空");
        if (marketDTO.getId() != null) {
            this.updateMarket(marketDTO);
            return;
        }
        MarketTypeEnum type = this.manualMarketType(marketDTO.getMarketType());
        ThrowsException.isTrue(tenantChannelPolicy == null && type != MarketTypeEnum.GENERAL,
                BaseErrorCode.PARAM, "当前平台仅可新建普通市场");
        marketDTO.setMarketType(type);
        marketRepository.saveMarket(marketDTO);
    }

    @Override
    public void updateMarket(MarketDTO marketDTO) {
        ThrowsException.isNull(marketDTO, BaseErrorCode.PARAM, "市场数据不能为空");
        MarketTypeEnum type = this.loadManualMarketType(marketDTO.getId());
        ThrowsException.isTrue(marketDTO.getMarketType() != null && marketDTO.getMarketType() != type,
                BaseErrorCode.PARAM, "不允许修改市场类型");
        marketDTO.setMarketType(type);
        marketRepository.updateMarket(marketDTO);
    }

    private MarketTypeEnum loadManualMarketType(Long marketId) {
        ThrowsException.isNull(marketId, BaseErrorCode.PARAM, "市场ID不能为空");
        MarketDTO market = marketRepository.queryMarket(marketId);
        ThrowsException.isNull(market, BaseErrorCode.NODATA, "市场不存在");
        return this.manualMarketType(market.getMarketType());
    }

    private MarketTypeEnum manualMarketType(MarketTypeEnum type) {
        ThrowsException.isTrue(type == MarketTypeEnum.EXCLUSIVE, BaseErrorCode.PARAM, "专属市场由系统维护");
        ThrowsException.isTrue(type == MarketTypeEnum.AUTHORIZED && tenantChannelPolicy == null,
                BaseErrorCode.PARAM, "仅总平台可管理授权市场");
        return type == null ? MarketTypeEnum.GENERAL : type;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createExclusiveMarket(MarketDTO market, Long channelId) {
        ThrowsException.isNull(market, BaseErrorCode.PARAM, "市场数据不能为空");
        ThrowsException.isTrue(market.getId() != null, BaseErrorCode.PARAM, "专属市场不允许指定ID");
        ThrowsException.isNull(channelId, BaseErrorCode.PARAM, "渠道账号不能为空");
        ThrowsException.isFalse(this.isTenantChannel(channelId), BaseErrorCode.PARAM, "专属市场仅限租户渠道");
        market.setMarketType(MarketTypeEnum.EXCLUSIVE);
        // 通用计数更新会过滤专属市场，首条绑定随市场一起初始化。
        market.setSubBindNum(1);
        marketRepository.saveMarket(market);
        MarketChannelRelationDTO relation = new MarketChannelRelationDTO();
        relation.setMarketId(market.getId());
        relation.setUserId(channelId);
        relation.setState(CommonEnum.YesOrNo.YES);
        marketRepository.createMarketBind(relation);
        return market.getId();
    }

    private boolean isTenantChannel(Long channelId) {
        return tenantChannelPolicy != null && tenantChannelPolicy.isTenantChannel(channelId);
    }

    /**
     * 渠道商绑定市场, 新建绑定关系时累加市场 sub_bind_num
     */
    private Long bindMarket(ClientBindMarketReq req) {
        MarketChannelRelationDTO exist = marketRepository.queryAccountIsBindMarket(req);
        MarketChannelRelationDTO marketChannelRelationDTO = TransferUtils.transfer(req, MarketChannelRelationDTO::new);
        marketChannelRelationDTO.setState(CommonEnum.YesOrNo.YES);
        if (exist == null) {
            marketRepository.createMarketBind(marketChannelRelationDTO);
            marketRepository.alterMarketData(UpdateMarketDataReq.buildUpdateMarketDataReq(
                    req.getMarketId(), MarketEnum.NumType.SUB_BIND_NUM, 1));
        } else {
            marketChannelRelationDTO.setId(exist.getId());
            marketRepository.updateMarketBind(marketChannelRelationDTO);
        }
        return marketChannelRelationDTO.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long appChannelBindMarket(ClientBindMarketReq req) {
        ThrowsException.isNull(req.getUserId(), BaseErrorCode.PARAM, "渠道账号不能为空");
        MarketTypeEnum type = this.loadManualMarketType(req.getMarketId());
        if (type == MarketTypeEnum.GENERAL) {
            ThrowsException.isTrue(this.isTenantChannel(req.getUserId()), BaseErrorCode.PARAM, "普通市场仅限内部渠道");
        } else if (type == MarketTypeEnum.AUTHORIZED) {
            ThrowsException.isFalse(this.isTenantChannel(req.getUserId()), BaseErrorCode.PARAM, "授权市场仅限租户渠道");
        }
        req.setBindType(AccountEnum.Identity.CHANNEL);
        return this.bindMarket(req);
    }

    @Override
    public List<MarketChannelRelationDTO> queryMarketSuppliers(Long marketId) {
        MarketRelationQuery query = new MarketRelationQuery();
        query.setMarketId(marketId);
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_SUPPLIER);
        return marketRepository.bindList(query);
    }

    @Override
    public void createMarketSupplier(MarketChannelRelationDTO relation) {
        marketRepository.createMarketSupplier(relation);
    }

    @Override
    public boolean existsMarketGoods(Long marketId, Long spuId) {
        return marketRepository.existsMarketGoods(marketId, spuId);
    }

    @Override
    public void createMarketGoods(Long marketId, Long spuId) {
        marketRepository.createMarketGoods(marketId, spuId);
    }

    @Override
    public void removeMarketSuppliers(Long marketId, List<Long> supplierIds) {
        marketRepository.removeMarketSuppliers(marketId, supplierIds);
    }

    @Override
    public List<MarketChannelRelationDTO> querySupplierMarkets(Long supplierId) {
        MarketRelationQuery query = new MarketRelationQuery();
        query.setTargetId(supplierId);
        query.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_SUPPLIER);
        return marketRepository.bindList(query);
    }

    /**
     * 渠道商绑定市场列表: 绑定关系与市场两张表分别取数后在此组装
     *
     * @param req 查询入参(绑定账号 + 市场名称/分类过滤 + 排序)
     * @return 绑定市场视图, 视图主键为绑定关系主键
     */
    @Override
    public List<BindMarketVO> queryBindMarket(BindMarketListReq req) {
        if (req.getBindAccountId() == null) {
            return Collections.emptyList();
        }
        MarketRelationQuery bindQuery = new MarketRelationQuery();
        bindQuery.setTargetId(req.getBindAccountId());
        bindQuery.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_CHANNEL);
        Map<Long, Long> marketIdToBindId = marketRepository.bindList(bindQuery).stream()
                .collect(Collectors.toMap(MarketChannelRelationDTO::getMarketId, MarketChannelRelationDTO::getId, (first, second) -> first));
        if (marketIdToBindId.isEmpty()) {
            return Collections.emptyList();
        }

        MarketQuery marketQuery = new MarketQuery();
        marketQuery.resetQueryList();
        marketQuery.setIdList(CollUtil.newArrayList(marketIdToBindId.keySet()));
        marketQuery.setMarketName(req.getMarketName());
        marketQuery.setCategoryId(req.getCategoryId());
        return marketRepository.queryMarketList(marketQuery).getRecords().stream()
                .sorted(this.bindMarketComparator(req))
                .map(market -> this.toBindMarketVO(marketIdToBindId.get(market.getId()), market))
                .collect(Collectors.toList());
    }

    /**
     * 绑定市场排序: 默认创建时间倒序, 编码 1 时间 / 2 商品数量, 方向取 sortMode
     *
     * @param req 查询入参
     * @return 市场比较器
     */
    private Comparator<MarketDTO> bindMarketComparator(BindMarketListReq req) {
        QuerySupport.SortItem sortItem = CollUtil.getFirst(req.getSortItems());
        boolean asc = sortItem != null && "ASC".equalsIgnoreCase(sortItem.mode());
        if (sortItem != null && BindMarketListReq.SortField.GOODS_NUM.getField().equals(sortItem.field())) {
            Comparator<MarketDTO> byGoodsNum = Comparator.comparingInt(
                    (MarketDTO market) -> market.getGoodsNum() == null ? 0 : market.getGoodsNum());
            return asc ? byGoodsNum : byGoodsNum.reversed();
        }
        if (asc) {
            return Comparator.comparing(MarketDTO::getCreateTime, Comparator.nullsLast(Comparator.naturalOrder()));
        }
        return Comparator.comparing(MarketDTO::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    /**
     * 绑定市场视图组装: 主键取绑定关系 id, 展示字段取市场
     *
     * @param bindId 绑定关系主键
     * @param market 市场
     * @return 绑定市场视图
     */
    private BindMarketVO toBindMarketVO(Long bindId, MarketDTO market) {
        BindMarketVO vo = new BindMarketVO();
        vo.setId(bindId);
        vo.setMarketId(market.getId());
        vo.setMarketName(market.getMarketName());
        vo.setMarketLogo(market.getMarketLogo());
        vo.setMarketDesc(market.getMarketDesc());
        vo.setGoodsNum(market.getGoodsNum());
        vo.setSubBindNum(market.getSubBindNum());
        vo.setMarketType(market.getMarketType());
        return vo;
    }

    /**
     * 市场已绑用户列表
     *
     * @param query 查询入参(市场 id + 可选用户范围)
     * @return 市场用户视图, 按绑定关系 id 降序
     */
    @Override
    public List<MarketRelationVO> queryMarketUser(MarketRelationQuery query) {
        if (CollUtil.isEmpty(query.getMarketIdList())) {
            return Collections.emptyList();
        }
        return marketRepository.bindList(query).stream().map(bind -> {
            MarketRelationVO vo = new MarketRelationVO();
            vo.setId(bind.getUserId());
            vo.setUserName(bind.getUserName());
            vo.setBindTime(bind.getCreateTime());
            return vo;
        }).collect(Collectors.toList());
    }



    @Override
    public void alterMarketData(UpdateMarketDataReq req) {
        marketRepository.alterMarketData(req);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void increaseSellNum(List<SkuOrderMessageVO> skuOrderList) {
        if (CollUtil.isEmpty(skuOrderList)) {
            return;
        }
        // 先按 SPU 聚合, 避免同 SPU 多 SKU 行重复扇出
        Map<Long, Integer> spuDeltaMap = new HashMap<>();
        for (SkuOrderMessageVO item : skuOrderList) {
            if (item == null || item.getSpuId() == null || item.getCount() == null || item.getCount() <= 0) {
                continue;
            }
            spuDeltaMap.merge(item.getSpuId(), item.getCount(), Integer::sum);
        }
        if (spuDeltaMap.isEmpty()) {
            return;
        }
        Map<Long, List<Long>> marketIdsBySpu = marketRepository.marketIdsBySpuIds(spuDeltaMap.keySet());
        if (CollUtil.isEmpty(marketIdsBySpu)) {
            return;
        }
        Map<Long, Integer> marketDeltaMap = new HashMap<>();
        spuDeltaMap.forEach((spuId, delta) -> {
            List<Long> marketIds = marketIdsBySpu.get(spuId);
            if (CollUtil.isEmpty(marketIds)) {
                return;
            }
            marketIds.stream()
                    .filter(Objects::nonNull)
                    .distinct()
                    .forEach(marketId -> marketDeltaMap.merge(marketId, delta, Integer::sum));
        });
        marketDeltaMap.forEach((marketId, delta) -> marketRepository.alterMarketData(
                UpdateMarketDataReq.buildUpdateMarketDataReq(marketId, MarketEnum.NumType.SELL_NUM, delta)));
        int quantityTotal = spuDeltaMap.values().stream().mapToInt(Integer::intValue).sum();
        log.info("[market][sell-num] 市场销量累加完成 skuOrderLineCount={} quantityTotal={} spuCount={} marketCount={}",
                skuOrderList.size(), quantityTotal, spuDeltaMap.size(), marketDeltaMap.size());
    }

    @Override
    public List<MarketRpcVO> queryAccountBindMarket(Long accountId) {
        BindMarketListReq req = new BindMarketListReq();
        req.setBindAccountId(accountId);
        List<BindMarketVO> list = this.queryBindMarket(req);
        return TransferUtils.transfers(list, MarketRpcVO.class);
    }

    @Override
    public Long queryExclusiveMarketId(Long channelId) {
        if (channelId == null) {
            return null;
        }
        MarketRelationQuery bindQuery = new MarketRelationQuery();
        bindQuery.setTargetId(channelId);
        bindQuery.setRelationType(GoodsRelationEnum.GoodsRelation.MARKET_CHANNEL);
        List<Long> marketIds = marketRepository.bindList(bindQuery).stream()
                .map(MarketChannelRelationDTO::getMarketId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(marketIds)) {
            return null;
        }
        MarketQuery query = new MarketQuery();
        query.resetQueryList();
        query.setIdList(marketIds);
        query.setMarketType(MarketEnum.MarketTypeEnum.EXCLUSIVE);
        return marketRepository.queryMarketList(query).getRecords().stream()
                .map(MarketDTO::getId)
                .findFirst()
                .orElse(null);
    }
}
