package com.newzkl.platform.base.biz.market.domain.relation.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.api.FinanceApi;
import com.newzkl.platform.base.biz.market.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.GoodsRelationRepository;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.MarketRepository;
import com.newzkl.platform.base.biz.market.domain.adapt.api.StoreGoodsApi;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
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
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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

    /**
     * 升序排序方向字面量
     *
     * <p>排序包装器按 {@code "ASC"}(忽略大小写) 判定升序, 其余一律降序, 故此处与包装器口径逐字对齐</p>
     */
    private static final String ASC_SORT_MODE = "ASC";

    /**
     * 降序排序方向字面量
     *
     * <p>与排序包装器判定口径逐字对齐, 用于显式声明"销量优先 / 利润 / 综合默认"的降序语义</p>
     */
    private static final String DESC_SORT_MODE = "DESC";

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

    /**
     * 渠道商选品候选列表
     *
     * <p>范围口径: 财务配置 {@code palletScope} 决定候选边界 —— {@code ALL_PLATFORM} 取全部在售 SPU;
     * {@code BIND_MARKET} 先取"渠道商已绑市场 ⋈ 市场商品"的全集 spuId 再收敛候选。</p>
     *
     * <p>三条硬约束(96 选品缺陷修复):</p>
     * <ul>
     *   <li>F1: {@code BIND_MARKET} 且候选集合为空 → 直接返回空分页, 语义是"空范围",
     *       不进入 {@code spuPage} 查询; 不得依赖下游 wrapper「空集合不加 IN」的隐式行为(否则退化为全平台)</li>
     *   <li>F2: 关系表只取<b>全集 id</b>(不分页), 分页只作用于最终 SPU 查询</li>
     *   <li>F4: 分类 / 销售价区间(元→分) 透传到 SPU 查询; {@code marketId} 仅在 {@code BIND_MARKET} 下收敛,
     *       全平台分支<b>忽略</b> {@code marketId}(全平台商品无市场维度可收敛, 前端该项仅在进入某一货盘时才有值)</li>
     * </ul>
     *
     * @param req 选品查询入参(分页 + 名称 + 分类 + 价格区间 + 市场 + 排序方案码)
     * @return 选品候选分页
     */
    @Override
    public Page<GoodsRelationListVO> channelQuerySelectGoodsList(MarketGoodsPageQuery req) {
        Long channelId = SecurityUtils.getAccountId();

        // 1. 查询渠道商配置
        ChannelEnum.PalletScope palletScope = financeApi.getPalletScope(channelId);

        SpuQuery spuQuery = new SpuQuery().reset(req);
        spuQuery.setName(req.getGoodsName());
        // 排序: 前端只传方案码, 方向由方案码决定(见 resolveSortMode)
        spuQuery.setSortField(req.getSortField());
        List<String> sortMode = resolveSortMode(req);
        if (CollUtil.isNotEmpty(sortMode)) {
            spuQuery.setSortMode(sortMode);
        }
        // 筛选: 平台分类 + 销售价区间(入参单位为元, SPU 查询按分比较)
        if (req.getCategoryId() != null) {
            spuQuery.setCategoryId(req.getCategoryId());
        }
        if (req.getSalePriceL() != null) {
            spuQuery.setSalePriceStart(Money.of(BigDecimal.valueOf(req.getSalePriceL())));
        }
        if (req.getSalePriceR() != null) {
            spuQuery.setSalePriceEnd(Money.of(BigDecimal.valueOf(req.getSalePriceR())));
        }
        if (ChannelEnum.PalletScope.BIND_MARKET == palletScope) {
            // 绑定的市场商品：查询绑定了什么市场，市场有什么商品，将并集的 spu id 传入 spu facade
            List<MarketGoodsRelationDTO> relationList = queryBindMarketGoods(req, channelId);
            List<Long> allSpuIds = relationList.stream().map(MarketGoodsRelationDTO::getGoodsId).distinct().toList();
            if (CollUtil.isEmpty(allSpuIds)) {
                // 空候选 = 空范围: 不回落到"全平台", 也不进 spuPage
                log.debug("[market][selection] 绑定市场候选集为空, 返回空分页: channelId={}", channelId);
                return emptyPage(req);
            }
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
     * 构造空分页(沿用请求分页参数, 总数为 0)
     *
     * @param req 查询入参
     * @return 记录为空的分页对象
     */
    private Page<GoodsRelationListVO> emptyPage(MarketGoodsPageQuery req) {
        long pageNo = req.getPageNo() == null ? 1L : req.getPageNo();
        long pageSize = req.getPageSize() == null ? 10L : req.getPageSize();
        Page<GoodsRelationListVO> page = new Page<>(pageNo, pageSize);
        page.setTotal(0L);
        return page;
    }

    /**
     * 解析排序方向
     *
     * <p>前端只传排序方案码({@code SpuQuery.SpuSortType} 的 code)且不传 {@code sortMode};
     * <b>缺失方向时包装器对全部方案码一律按升序兜底</b>({@code QuerySupport#doSortHandle} 初始方向为
     * {@code ASC}), 使"销量优先 / 利润 / 综合"这类本应降序的方案反而升序。
     * 故这里按方案码显式补齐方向: 供货价({@link SpuQuery.SpuSortType#SUPPLIER_PRICE}、"供货价低")为升序
     * {@code ASC}, 其余(默认综合 / 销量优先 / 利润)为降序 {@code DESC}; 调用方显式传了 {@code sortMode} 时原样沿用。</p>
     *
     * <p>只在领域侧补, 不改全局 wrapper 的兜底行为(其它查询依赖既有口径)。</p>
     *
     * @param req 查询入参
     * @return 与 {@code sortField} 按下标对应的方向列表; 无排序字段且未显式传方向时返回 null
     */
    private List<String> resolveSortMode(MarketGoodsPageQuery req) {
        if (CollUtil.isNotEmpty(req.getSortMode())) {
            return req.getSortMode();
        }
        if (CollUtil.isEmpty(req.getSortField())) {
            return null;
        }
        return req.getSortField().stream().map(this::defaultSortMode).toList();
    }

    /**
     * 单个排序方案码的默认方向
     *
     * @param sortCode 排序方案码(数字字符串)
     * @return {@code ASC} / {@code DESC}
     */
    private String defaultSortMode(String sortCode) {
        if (!NumberUtil.isNumber(sortCode)) {
            return DESC_SORT_MODE;
        }
        return SpuQuery.SpuSortType.SUPPLIER_PRICE.getCode().equals(NumberUtil.parseInt(sortCode))
                ? ASC_SORT_MODE
                : DESC_SORT_MODE;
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
     * 绑定的市场商品：取"已绑市场 ⋈ 市场商品"关系的<b>全集</b> spuId
     *
     * <p>F2 口径: 关系表查询必须不分页 —— 候选集是最终 SPU 分页的输入, 若继承请求的
     * {@code pageNo/pageSize}, 候选集会被截断成关系表第 N 页(默认 10 条), 商品越多漏得越多。
     * 故这里构造独立的 {@link GoodsRelationQuery}, 只带市场维度条件, 走
     * {@code queryGoodsRelationListByDTO}(该实现内部强制 {@code nonPaged=true})。</p>
     *
     * <p>F4 口径: {@code marketId} 只在 {@code BIND_MARKET} 下收敛 —— 指定市场必须属于该渠道商
     * 已绑市场, 否则交集为空; 未指定则取全部已绑市场。</p>
     *
     * @param req       选品查询入参(仅取 marketId)
     * @param channelId 渠道商账号ID
     * @return 候选商品关系全集; 未绑市场或指定市场越界时返回空列表
     */
    private List<MarketGoodsRelationDTO> queryBindMarketGoods(MarketGoodsPageQuery req, Long channelId) {
        // 1. 查询渠道商绑定的市场
        BindMarketListReq bindReq = new BindMarketListReq();
        bindReq.setBindAccountId(channelId);
        List<BindMarketVO> bindMarkets = marketRepository.queryBindMarket(bindReq);

        if (CollUtil.isEmpty(bindMarkets)) {
            return new ArrayList<>();
        }

        // 2. 市场维度收敛: 指定市场时只认已绑市场, 越界即空集
        List<Long> marketIds = bindMarkets.stream()
                .map(BindMarketVO::getMarketId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (req.getMarketId() != null) {
            marketIds = marketIds.contains(req.getMarketId()) ? List.of(req.getMarketId()) : new ArrayList<>();
        }
        if (CollUtil.isEmpty(marketIds)) {
            return new ArrayList<>();
        }

        // 3. 查询这些市场的商品关系, 取并集的 spuId(不分页)
        GoodsRelationQuery query = new GoodsRelationQuery();
        query.setMarketIdList(marketIds);
        return goodsRelationRepository.queryGoodsRelationListByDTO(query);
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
            throw new BusinessException(SpuErrorCode.NOT_EXIST_OR_STATE_ERROR);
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
