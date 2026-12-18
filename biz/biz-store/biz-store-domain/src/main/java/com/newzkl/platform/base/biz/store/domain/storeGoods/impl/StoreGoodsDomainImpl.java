package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.*;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.model.dto.StateNotifyDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.DistributionRandomQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.req.DistributionsUpdateReq;
import com.newzkl.platform.base.biz.store.model.req.GoodsStateAlterReq;
import com.newzkl.platform.base.biz.store.model.req.StoreGoodsUpdateAggReq;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.*;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.MarketErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.constant.StoreErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import com.newzkl.platform.base.common.ddd.spi.GoodsSalesProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author niu
 * @description:
 * @date 2024/4/2 14:01
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class StoreGoodsDomainImpl implements StoreGoodsDomain {

    private final StoreGoodsRepository storeGoodsRepository;
    private final GoodsApi goodsApi;
    private final MarketApi marketApi;
    private final ChannelApi channelApi;
    /** 商品位出站端口(biz-finance): 上架扣位 / 下架返位 */
    private final GoodsSeatApi goodsSeatApi;
    /** 用户收藏出站端口(biz-user): 上下架联动收藏有效性 */
    private final UserCollectionApi userCollectionApi;
    /** 商品销量提供方(反向扩展点): 未装配时跳过销量回填 */
    private final ObjectProvider<GoodsSalesProvider> goodsSalesProvider;
    private final AccountApi accountApi;
    /** 内容服务出站端口(biz-content): 创建商品营销视频 */
    private final ContentApi contentApi;
    private final StoreGoodsMarketActivityApi marketActivityApi;
    /** 门店事件出站端口: 渠道商选品事件投递 */
    private final StoreEventApi storeEventApi;

    /**
     * {@inheritDoc}
     *
     * <p>方向口径:</p>
     * <ul>
     *   <li>目标态 {@link SpuEnum.State#SALE}(平台重新上架): 仅把子状态为平台下架的行恢复为
     *       {@code UNLISTED + NONE}(无原因下架), <b>不直接置 {@code LISTED}</b>, 不替渠道商上架;</li>
     *   <li>其余目标态(平台下架 {@code PLATFORM_DOWN} / 供应商下架 {@code DOWN}): 仅覆盖已上架行与
     *       无原因/渠道商自行下架/信息变更下架的行，统一落为 {@code UNLISTED + PLATFORM_UNLISTED};
     *       待上架、平台门店下架等子状态保持原样。</li>
     * </ul>
     *
     * <p>空 {@code spuIdList} 直接返回(幂等); 重复上下架按条件更新, 对库无副作用。</p>
     */
    @Override
    public void upDownEvent(SpuEnum.State enable, List<Long> spuIdList) {
        List<Long> spuIds = spuIdList == null ? Collections.emptyList() : spuIdList.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(spuIds)) {
            return;
        }
        StoreGoodsQuery storeGoodsQuery = new StoreGoodsQuery();
        storeGoodsQuery.setSpuIdList(spuIds);

        if (SpuEnum.State.SALE == enable) {
            // 平台重新上架: 只恢复商品级行与可售 SKU 行, 不可售 SKU 行保持平台下架
            List<StoreGoodsDTO> rows = storeGoodsRepository.queryDistributionsList(storeGoodsQuery);
            if (CollUtil.isEmpty(rows)) {
                // 无铺货行时保留原批量恢复口径
                StoreGoodsDTO emptyRestoreDTO = new StoreGoodsDTO();
                emptyRestoreDTO.setState(StoreGoodsEnum.State.UNLISTED);
                emptyRestoreDTO.setSubState(StoreGoodsEnum.SubState.NONE);
                StoreGoodsQuery emptyRestoreQuery = new StoreGoodsQuery();
                emptyRestoreQuery.setSpuIdList(spuIds);
                emptyRestoreQuery.setSubState(StoreGoodsEnum.SubState.PLATFORM_UNLISTED);
                storeGoodsRepository.update(emptyRestoreDTO, emptyRestoreQuery);
                return;
            }
            Map<Long, Set<Long>> unavailableSkuIdMap = new HashMap<>();
            List<Long> restoreIdList = new ArrayList<>();
            for (StoreGoodsDTO row : rows) {
                if (StoreGoodsEnum.SubState.PLATFORM_UNLISTED != row.getSubState()) {
                    continue;
                }
                if (StoreGoodsEnum.Type.SPU == row.getDataType()) {
                    restoreIdList.add(row.getId());
                    continue;
                }
                Long spuId = resolveSpuId(row, rows);
                if (spuId == null || row.getSkuId() == null) {
                    continue;
                }
                if (!unavailableSkuIdMap.computeIfAbsent(spuId, this::unavailableSkuIdSet)
                        .contains(row.getSkuId())) {
                    restoreIdList.add(row.getId());
                }
            }
            if (CollUtil.isEmpty(restoreIdList)) {
                return;
            }
            StoreGoodsDTO restoreDTO = new StoreGoodsDTO();
            restoreDTO.setState(StoreGoodsEnum.State.UNLISTED);
            restoreDTO.setSubState(StoreGoodsEnum.SubState.NONE);
            StoreGoodsQuery restoreQuery = new StoreGoodsQuery();
            restoreQuery.setIdList(restoreIdList);
            storeGoodsRepository.update(restoreDTO, restoreQuery);
            return;
        }
        // 平台/供应商下架: 已上架行与可下架原因行统一落为平台下架; 待上架/平台门店下架保持原样
        List<Long> downIdList = storeGoodsRepository.queryDistributionsList(storeGoodsQuery).stream()
                .filter(StoreGoodsDomainImpl::isPlatformDownTarget)
                .map(StoreGoodsDTO::getId)
                .filter(Objects::nonNull)
                .toList();
        if (CollUtil.isEmpty(downIdList)) {
            return;
        }
        StoreGoodsDTO storeGoodsDTO = new StoreGoodsDTO();
        storeGoodsDTO.setState(StoreGoodsEnum.State.UNLISTED);
        storeGoodsDTO.setSubState(StoreGoodsEnum.SubState.PLATFORM_UNLISTED);
        StoreGoodsQuery downQuery = new StoreGoodsQuery();
        downQuery.setIdList(downIdList);
        storeGoodsRepository.update(storeGoodsDTO, downQuery);
    }

    /**
     * 判断平台下架是否覆盖该铺货行
     *
     * <p>已上架行，以及无原因/渠道商自行下架/信息变更下架的行可被平台下架覆盖；
     * 待上架与平台门店下架保持原状。</p>
     *
     * @param row 铺货行
     * @return 需要落为平台下架时返回 true
     */
    private static boolean isPlatformDownTarget(StoreGoodsDTO row) {
        if (StoreGoodsEnum.State.LISTED == row.getState()) {
            return true;
        }
        if (StoreGoodsEnum.State.UNLISTED != row.getState()) {
            return false;
        }
        return StoreGoodsEnum.SubState.NONE == row.getSubState()
                || StoreGoodsEnum.SubState.CHANNEL_UNLISTED == row.getSubState()
                || StoreGoodsEnum.SubState.GOODS_CHANGED_UNLISTED == row.getSubState();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void increaseSellNum(List<SkuOrderMessageVO> skuOrderList) {
        if (CollUtil.isEmpty(skuOrderList)) {
            return;
        }
        Map<Long, Map<Long, Integer>> storeSpuDeltaMap = new HashMap<>();
        Map<Long, Map<Long, Integer>> storeSkuDeltaMap = new HashMap<>();
        for (SkuOrderMessageVO item : skuOrderList) {
            if (item == null || item.getStoreId() == null
                    || item.getCount() == null || item.getCount() <= 0) {
                continue;
            }
            if (item.getSpuId() != null) {
                storeSpuDeltaMap.computeIfAbsent(item.getStoreId(), key -> new HashMap<>())
                        .merge(item.getSpuId(), item.getCount(), Integer::sum);
            }
            if (item.getSkuId() != null) {
                storeSkuDeltaMap.computeIfAbsent(item.getStoreId(), key -> new HashMap<>())
                        .merge(item.getSkuId(), item.getCount(), Integer::sum);
            }
        }
        storeSpuDeltaMap.forEach((storeId, spuDeltaMap) ->
                spuDeltaMap.forEach((spuId, delta) -> storeGoodsRepository.increaseSellNum(storeId, spuId, delta)));
        storeSkuDeltaMap.forEach((storeId, skuDeltaMap) ->
                skuDeltaMap.forEach((skuId, delta) -> storeGoodsRepository.increaseSkuSellNum(storeId, skuId, delta)));
    }

    @Override
    public Map<Long, Integer> channelSpuSellNum(Long channelId, List<Long> spuIds) {
        if (channelId == null || CollUtil.isEmpty(spuIds)) {
            return new HashMap<>();
        }
        List<Long> distinctSpuIds = spuIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(distinctSpuIds)) {
            return new HashMap<>();
        }
        Map<Long, Integer> sellNumMap = storeGoodsRepository.sumSellNumBySpu(channelId, distinctSpuIds);
        return sellNumMap == null ? new HashMap<>() : sellNumMap;
    }

    /**
     * {@inheritDoc}
     *
     * <p>只命中当前已上架行；条件更新带 {@code state = LISTED}，重复消费或并发消费时
     * 第二次更新命中 0 行，不重复返还商品位。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void downByGoodsChange(Long spuId) {
        if (spuId == null) {
            return;
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setSpuId(spuId);
        List<StoreGoodsDTO> rows = storeGoodsRepository.queryDistributionsList(query);
        if (CollUtil.isEmpty(rows)) {
            log.info("[store][sku-price] 商品无铺货行, 跳下架 spuId={}", spuId);
            return;
        }
        List<StoreGoodsDTO> listedRows = rows.stream()
                .filter(row -> StoreGoodsEnum.State.LISTED == row.getState())
                .toList();
        if (CollUtil.isEmpty(listedRows)) {
            return;
        }
        StoreGoodsDTO update = new StoreGoodsDTO();
        update.setState(StoreGoodsEnum.State.UNLISTED);
        update.setSubState(StoreGoodsEnum.SubState.GOODS_CHANGED_UNLISTED);
        StoreGoodsQuery updateQuery = new StoreGoodsQuery();
        updateQuery.setSpuId(spuId);
        updateQuery.setState(StoreGoodsEnum.State.LISTED);
        int effectRows = storeGoodsRepository.update(update, updateQuery);
        if (effectRows <= 0) {
            return;
        }
        // 商品位按商品级行返还; 无商品级行时退化为首个已上架行, 避免按 SKU 行重复返位
        List<StoreGoodsDTO> notifyRows = listedRows.stream()
                .filter(row -> StoreGoodsEnum.Type.SPU == row.getDataType())
                .toList();
        if (CollUtil.isEmpty(notifyRows)) {
            notifyRows = List.of(listedRows.get(0));
        }
        for (StoreGoodsDTO notifyRow : notifyRows) {
            notifyStateChange(PurseEnum.User.CHANNEL, StoreGoodsEnum.State.UNLISTED,
                    notifyRow.getChannelId(), notifyRow.getId(), resolveSpuId(notifyRow, rows));
        }
        log.info("[store][sku-price] 采购价上涨下架完成 spuId={} effectRows={}", spuId, effectRows);
    }

    /**
     * {@inheritDoc}
     *
     * <p>SPU 行取 SPU 聚合价, SKU 行取对应 SKU 价; 已删除 SKU 的存量行只刷文本, 不篡改价格。
     * 规格新增产生的缺失 SKU 补待上架行, 售价留空由门店定价。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int refreshSnapshot(Long spuId) {
        if (spuId == null) {
            return 0;
        }
        ApiSpuVO spu = goodsApi.spu(spuId);
        if (spu == null) {
            return 0;
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setSpuId(spuId);
        List<StoreGoodsDTO> rows = storeGoodsRepository.queryDistributionsList(query);
        if (CollUtil.isEmpty(rows)) {
            return 0;
        }

        // 凭证由采购入口按渠道归属定价。样板店复制可能保留源 goodsId，须同时匹配渠道和门店
        Map<Long, Long> voucherChannels = rows.stream().filter(StoreGoodsDomainImpl::isPurchaseParent)
                .collect(Collectors.toMap(StoreGoodsDTO::getId, StoreGoodsDTO::getChannelId));
        if (!voucherChannels.isEmpty()) {
            rows = rows.stream().filter(row -> {
                Long channelId = voucherChannels.get(row.getGoodsId());
                return channelId == null || !channelId.equals(row.getChannelId()) || !channelId.equals(row.getStoreId());
            }).toList();
            if (rows.isEmpty()) {
                return 0;
            }
        }

        List<ApiSkuVO> skuList = goodsApi.skuList(spuId);
        Map<Long, ApiSkuVO> skuMap = (skuList == null ? List.<ApiSkuVO>of() : skuList).stream()
                .filter(sku -> sku.getId() != null)
                .collect(Collectors.toMap(ApiSkuVO::getId, sku -> sku, (left, right) -> left));
        StoreGoodsInfo spuInfo = buildSpuSnapshot(spu);
        List<StoreGoodsDTO> updates = new ArrayList<>(rows.size());
        List<StoreGoodsDTO> parents = new ArrayList<>();
        Map<String, Set<Long>> existingSkuIdsByScope = new HashMap<>();
        for (StoreGoodsDTO row : rows) {
            StoreGoodsDTO update = new StoreGoodsDTO();
            update.setId(row.getId());
            update.setName(spu.getName());
            update.setSpuCode(spu.getCode());
            update.setSpuCategoryId(spu.getCategoryId());
            update.setGoodsInfo(TransferUtils.transfer(spuInfo, StoreGoodsInfo::new));
            if (StoreGoodsEnum.Type.SKU == row.getDataType()) {
                // 按渠道/门店归属判重, 兼容旧数据 SKU 行 goodsId 未指向新父行的历史结构
                existingSkuIdsByScope.computeIfAbsent(
                                snapshotScopeKey(row.getChannelId(), row.getStoreId()), key -> new HashSet<>())
                        .add(row.getSkuId());
                ApiSkuVO sku = skuMap.get(row.getSkuId());
                if (sku != null && isAvailableSku(sku)) {
                    update.setSupplierPrice(sku.getSalePrice());
                    update.setUnitPrice(sku.getUnitPrice());
                }
            } else {
                parents.add(row);
                update.setSupplierPrice(spu.getSalePrice());
                update.setUnitPrice(spu.getUnitPrice());
            }
            updates.add(update);
        }
        storeGoodsRepository.batchUpdateStoreGoods(updates);

        // 规格新增后 live SKU 可能没有铺货行: 补 PENDING_LISTING 行, 售价留空由门店定价
        List<StoreGoodsDTO> newRows = new ArrayList<>();
        for (StoreGoodsDTO parent : parents) {
            Set<Long> existingSkuIds = existingSkuIdsByScope.computeIfAbsent(
                    snapshotScopeKey(parent.getChannelId(), parent.getStoreId()), key -> new HashSet<>());
            for (ApiSkuVO sku : skuMap.values()) {
                if (!isAvailableSku(sku) || !existingSkuIds.add(sku.getId())) {
                    continue;
                }
                newRows.add(buildNewSkuRow(parent, spu, sku, spuInfo));
            }
        }
        if (CollUtil.isNotEmpty(newRows)) {
            storeGoodsRepository.batchSave(newRows);
        }
        return updates.size() + newRows.size();
    }

    /**
     * 铺货快照判重范围键
     *
     * @param channelId 渠道商账号ID
     * @param storeId   门店ID
     * @return 范围键
     */
    private static String snapshotScopeKey(Long channelId, Long storeId) {
        return channelId + ":" + storeId;
    }

    /**
     * 补建新增 SKU 的铺货行
     *
     * @param parent  商品级铺货行
     * @param spu     平台商品
     * @param sku     新增 SKU
     * @param spuInfo SPU 快照
     * @return 待保存铺货行
     */
    private static StoreGoodsDTO buildNewSkuRow(StoreGoodsDTO parent, ApiSpuVO spu,
                                                ApiSkuVO sku, StoreGoodsInfo spuInfo) {
        StoreGoodsDTO row = new StoreGoodsDTO();
        row.setGoodsId(parent.getId());
        row.setSpuId(spu.getId());
        row.setSkuId(sku.getId());
        row.setDataType(StoreGoodsEnum.Type.SKU);
        row.setMarketId(parent.getMarketId());
        row.setSource(parent.getSource());
        row.setStoreId(parent.getStoreId());
        row.setChannelId(parent.getChannelId());
        row.setName(spu.getName());
        row.setSpuCode(spu.getCode());
        row.setSpuCategoryId(spu.getCategoryId());
        row.setUnitPrice(sku.getUnitPrice());
        row.setSupplierPrice(sku.getSalePrice());
        row.setGoodsInfo(TransferUtils.transfer(spuInfo, StoreGoodsInfo::new));
        row.setState(StoreGoodsEnum.State.UNLISTED);
        row.setSubState(StoreGoodsEnum.SubState.PENDING_LISTING);
        row.setSellNum(0);
        row.setVirtualSaleNum(0);
        return row;
    }

    /**
     * 构建 SPU 铺货快照
     *
     * @param spu 平台商品
     * @return 铺货快照
     */
    private static StoreGoodsInfo buildSpuSnapshot(ApiSpuVO spu) {
        StoreGoodsInfo info = new StoreGoodsInfo();
        info.setSpuName(spu.getName());
        info.setSpuImg(spu.getImg());
        info.setTitle(spu.getTitle());
        info.setDeliverTimeType(spu.getDeliverTimeType());
        info.setMaxDeliverDay(spu.getMaxDeliverDay());
        return info;
    }

    /**
     * {@inheritDoc}
     *
     * <p>价格与状态解耦(P0-4): 请求带售价即无条件落库, 不再因为状态不是 {@code LISTED} 而整批跳过;
     * 状态变更只在请求显式携带 {@code goodsState} 时执行, 并复用上架守卫
     * (父行平台下架 / 商品未在售 / 售价非正)。</p>
     *
     * <p>保留 R2 已定行为: 按主键回查判父子、{@code goodsState→state} 显式映射、
     * 上架时父行取本次提交内最小售价并刷新上架时间。</p>
     *
     * <p>状态联动(F3): 仅请求显式携带 {@code goodsState} 且与父行原状态不同时触发
     * 商品位/收藏联动(见 {@link #notifyStateChange}); 纯改价不通知。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StateNotifyDTO updateAgg(StoreGoodsUpdateAggReq req) {
        List<DistributionsUpdateReq> updateReqs = req.getUpdateReqs();
        if (CollUtil.isEmpty(updateReqs)) {
            throw invalidDistributionException();
        }
        // 入参只有铺货记录主键, 不带数据类型: 先按主键回查库内真实行, 才能判定父子
        List<Long> idList = updateReqs.stream()
                .map(DistributionsUpdateReq::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (idList.size() != updateReqs.size()) {
            throw invalidDistributionException();
        }
        // 回查强制带渠道商: 非本人名下的主键查不到, 与记录不存在同样视为无效选品
        List<StoreGoodsDTO> dbRows = storeGoodsRepository.queryDistributionsByIds(req.getChannelId(), idList);
        Map<Long, StoreGoodsDTO> dbRowMap = dbRows.stream()
                .collect(Collectors.toMap(StoreGoodsDTO::getId, it -> it, (left, right) -> left));
        if (dbRowMap.size() != idList.size()) {
            throw invalidDistributionException();
        }

        // 父行 = 回查结果中商品级(SPU)的那一行, 不按提交数组首项位置判定
        StoreGoodsDTO spuRow = CollUtil.findOne(dbRows, it -> StoreGoodsEnum.Type.SPU == it.getDataType());
        if (spuRow == null) {
            throw invalidDistributionException();
        }

        // 请求字段名(goodsState)与铺货行字段名(state)不同, 必须显式映射, 不能依赖同名 Bean 拷贝
        StoreGoodsEnum.State goodsState = resolveGoodsState(updateReqs, spuRow.getId());
        // 未显式传状态 = 纯改价: 不改状态, 也不做上架守卫
        boolean stateChanged = goodsState != null;
        // 未购买门店: 降级为纯改价, 售价照常落库, 但不走上架(不改状态/不刷上架时间/不联动)
        if (stateChanged && StoreGoodsEnum.State.LISTED == goodsState && !isStorePurchased(req.getChannelId())) {
            goodsState = null;
            stateChanged = false;
        }
        if (stateChanged && StoreGoodsEnum.SubState.PLATFORM_UNLISTED == spuRow.getSubState()) {
            throw invalidDistributionException();
        }
        List<StoreGoodsDTO> distributions = new ArrayList<>(updateReqs.size());
        for (DistributionsUpdateReq updateReq : updateReqs) {
            StoreGoodsDTO distribution = TransferUtils.transfer(updateReq, StoreGoodsDTO::new);
            if (stateChanged) {
                StoreGoodsEnum.State rowState = updateReq.getGoodsState() != null
                        ? updateReq.getGoodsState() : goodsState;
                StoreGoodsEnum.SubState rowSubState = rowState == StoreGoodsEnum.State.LISTED
                        ? StoreGoodsEnum.SubState.NONE : StoreGoodsEnum.SubState.CHANNEL_UNLISTED;
                StoreGoodsDTO dbRow = dbRowMap.get(updateReq.getId());
                // 平台禁售原因不可被渠道商下架动作洗成可上架子状态
                if (rowState == StoreGoodsEnum.State.UNLISTED && dbRow != null
                        && dbRow.getSubState() != null && !dbRow.getSubState().isCanList()) {
                    rowSubState = dbRow.getSubState();
                }
                distribution.setState(rowState);
                distribution.setSubState(rowSubState);
            }
            distributions.add(distribution);
        }

        if (stateChanged && StoreGoodsEnum.State.LISTED == goodsState) {
            // 按商品上架跳过不可售 SKU 行, 避免其被一起置为已上架
            Set<Long> unavailableSkuIds = unavailableSkuIdSet(resolveSpuId(spuRow, dbRows));
            distributions.removeIf(distribution -> {
                StoreGoodsDTO dbRow = dbRowMap.get(distribution.getId());
                return dbRow != null && StoreGoodsEnum.Type.SKU == dbRow.getDataType()
                        && dbRow.getSkuId() != null && unavailableSkuIds.contains(dbRow.getSkuId());
            });
        }

        StateNotifyDTO stateNotifyDTO = new StateNotifyDTO();
        stateNotifyDTO.setChannelId(req.getChannelId());
        stateNotifyDTO.setDistributionId(spuRow.getId());
        stateNotifyDTO.setGoodsId(spuRow.getSpuId());
        stateNotifyDTO.setGoodsState(goodsState);

        // 改价: 只要带了售价就必须落库, 与目标状态无关
        for (StoreGoodsDTO distribution : distributions) {
            if (distribution.getSellPrice() != null) {
                validateSellPrice(distribution.getSellPrice());
            }
        }
        // 子状态以父行实际落库值为准: 平台禁售原因不会被渠道商下架动作覆盖
        StoreGoodsDTO parentDistribution = CollUtil.findOne(distributions,
                it -> Objects.equals(spuRow.getId(), it.getId()));
        stateNotifyDTO.setSubState(goodsState == null || parentDistribution == null
                ? null : parentDistribution.getSubState());

        if (stateChanged && StoreGoodsEnum.State.LISTED == goodsState) {
            // 上架一次只允许单个 SPU/门店: 混合范围会绕开父行上架守卫与售价下限校验
            Long parentSpuId = resolveSpuId(spuRow);
            boolean mixedScope = dbRows.stream()
                    .anyMatch(row -> !isSameListingScope(row, spuRow, parentSpuId));
            if (mixedScope) {
                throw invalidDistributionException();
            }
            // 上架: 父行售价取本次提交内最小售价并刷新上架时间
            Money minSellPrice = distributions.stream()
                    .map(StoreGoodsDTO::getSellPrice)
                    .filter(Objects::nonNull)
                    .min(Comparator.naturalOrder())
                    .orElse(Money.nullVal());
            validateSellPrice(minSellPrice);
            // 上架守卫: 商品须在售(父行平台下架上面已拦截)
            validateBeforeListing(List.of(spuRow));
            Map<Long, Money> submittedSellPrices = distributions.stream()
                    .filter(row -> row.getId() != null && row.getSellPrice() != null)
                    .collect(Collectors.toMap(StoreGoodsDTO::getId, StoreGoodsDTO::getSellPrice, (left, right) -> left));
            validateListingPurchasePrice(List.of(spuRow), submittedSellPrices);
            StoreGoodsDTO spuDistribution = CollUtil.findOne(distributions,
                    it -> Objects.equals(spuRow.getId(), it.getId()));
            spuDistribution.setSellPrice(minSellPrice);
            spuDistribution.setUpTime(LocalDateTime.now());
        }

        // 只提交有实际变更的行, 避免"只有主键"的空 SET 语句
        List<StoreGoodsDTO> changedRows = distributions.stream()
                .filter(StoreGoodsDomainImpl::hasPersistableChange)
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(changedRows)) {
            storeGoodsRepository.batchUpdateStoreGoods(changedRows);
        }

        // 处理营销视频：批量更新中只要有一个请求带了 materialId，就创建商品视频
        for (DistributionsUpdateReq updateReq : updateReqs) {
            Long materialId = updateReq.getMaterialId();
            Long videoId = spuRow.getVideoId();
            Long storeGoodsId = spuRow.getId();
            Long spuId = spuRow.getSpuId();
            ApiSpuVO spu = goodsApi.spu(spuId);
            ThrowsException.isTrue(spu == null || spu.getAccountId() == null, BaseErrorCode.NODATA, "商品供应商");
            if (videoId != null && materialId != null) {
                // 如果已有关联视频，先下架
                try {
                    contentApi.offlineGoodsVideo(videoId);
                    log.info("下架旧营销视频: storeGoodsId={}, oldVideoId={}", storeGoodsId, videoId);
                } catch (Exception e) {
                    log.error("下架旧营销视频失败: storeGoodsId={}, oldVideoId={}, error={}",
                            storeGoodsId, videoId, e.getMessage(), e);
                }

                // 创建新视频
                Long newVideoId = contentApi.createGoodsVideo(req.getChannelId(), materialId, storeGoodsId, spuId, spu.getAccountId(), updateReq.getVideoCategoryId());
                // 更新门店商品的 videoId
                StoreGoodsDTO updateDTO = new StoreGoodsDTO();
                updateDTO.setId(storeGoodsId);
                updateDTO.setVideoId(newVideoId);
                StoreGoodsInfo storeGoodsInfo = new StoreGoodsInfo();
                storeGoodsInfo.setMaterialId(materialId);
                updateDTO.setGoodsInfo(storeGoodsInfo);
                // 更新 goodsInfo 中的 materialId
                storeGoodsRepository.update(updateDTO, null);
            }
        }


        // 状态联动(F3): 仅请求显式带 goodsState 且与父行原状态不同才通知, 纯改价不通知
        if (stateChanged && spuRow.getState() != goodsState) {
            notifyStateChange(PurseEnum.User.getByRole(SecurityUtils.getIdentity()), goodsState, req.getChannelId(), spuRow.getId(), resolveSpuId(spuRow));
            if (goodsState == StoreGoodsEnum.State.LISTED) {
                publishMarketListing(spuRow, parentDistribution.getUpTime());
            }
        }
        return stateNotifyDTO;
    }

    /**
     * 判定该行是否带可写字段
     *
     * <p>批量更新走 {@code updateById}, 全部字段为 null 的行会生成不完整 SQL,
     * 因此在落库前把"只带主键"的行剔除</p>
     *
     * @param row 待落库的铺货行
     * @return 存在任一可写字段返回 true
     */
    private static boolean hasPersistableChange(StoreGoodsDTO row) {
        return row.getState() != null
                || row.getSubState() != null
                || row.getSellPrice() != null
                || row.getGoodsInfo() != null
                || row.getUpTime() != null;
    }

    /**
     * 校验销售价可用
     *
     * <p>售价为空(未设置语义)或非正数一律拒绝, 文案沿用 R2 既有口径</p>
     *
     * @param sellPrice 销售价
     */
    private static void validateSellPrice(Money sellPrice) {
        ThrowsException.isTrue(Money.isNull(sellPrice) || !sellPrice.greaterThanZero(), BaseErrorCode.PARAM, "销售价为空或小于0");
    }

    /**
     * 上架前置校验: 渠道商须已购买门店
     *
     * <p>仅渠道行 {@code store_permission=YES} 视为已购买; 渠道商ID缺失、渠道行不存在或状态缺省
     * 一律按未购买拒绝, 避免历史数据缺省值放行</p>
     *
     * @param channelId 渠道商账号ID
     */
    private void validateStorePurchased(Long channelId) {
        if (!isStorePurchased(channelId)) {
            throw new BusinessException(StoreErrorCode.STORE_NOT_PURCHASED);
        }
    }

    /**
     * 渠道商是否已购买门店
     *
     * <p>仅渠道行 {@code store_permission=YES} 视为已购买; 渠道商ID缺失、渠道行不存在或状态缺省
     * 一律按未购买处理</p>
     *
     * @param channelId 渠道商账号ID
     * @return 已购买返回 true
     */
    private boolean isStorePurchased(Long channelId) {
        return channelId != null && CommonEnum.YesOrNo.YES == channelApi.getStorePermission(channelId);
    }

    /**
     * 上架前置校验: 平台下架态与商品在售态
     *
     * <p>① 命中 {@code PLATFORM_UNLISTED}(平台下架) 或 {@code PLATFORM_STORE_UNLISTED}(平台门店下架)
     * 的行拒绝, 防止渠道商直调接口绕过平台禁售;
     * ② 关联商品 {@code spu.state} 必须为 {@code SALE}, 否则拒绝上架。</p>
     *
     * @param rows 待上架的商品级铺货行
     */
    private void validateBeforeListing(List<StoreGoodsDTO> rows) {
        ThrowsException.isTrue(CollUtil.isEmpty(rows), BaseErrorCode.NODATA.getCode(), "商品不存在");
        Map<Long, Set<Long>> unavailableSkuIdMap = new HashMap<>();
        for (StoreGoodsDTO row : rows) {
            if (isUnavailableSkuRow(row, unavailableSkuIdMap, rows)) {
                continue;
            }
            ThrowsException.isTrue(row.getSubState() != null && !row.getSubState().isCanList(),
                    StoreErrorCode.GOODS_PLATFORM_UNLISTED);
        }
        Map<Long, SpuEnum.State> spuStateMap = querySpuStateMap(rows);
        for (StoreGoodsDTO row : rows) {
            if (isUnavailableSkuRow(row, unavailableSkuIdMap, rows)) {
                continue;
            }
            Long spuId = resolveSpuId(row, rows);
            if (spuId == null) {
                continue;
            }
            ThrowsException.isTrue(SpuEnum.State.SALE != spuStateMap.get(spuId), StoreErrorCode.GOODS_NOT_ON_SALE);
        }
    }

    /**
     * 判断铺货行是否为不可售外部 SKU
     *
     * @param row                 铺货行
     * @param unavailableSkuIdMap   商品不可售 SKU 缓存
     * @return 不可售 SKU 行返回 true
     */
    private boolean isUnavailableSkuRow(StoreGoodsDTO row, Map<Long, Set<Long>> unavailableSkuIdMap,
                                        List<StoreGoodsDTO> scopeRows) {
        if (StoreGoodsEnum.Type.SKU != row.getDataType() || row.getSkuId() == null) {
            return false;
        }
        Long spuId = resolveSpuId(row, scopeRows);
        if (spuId == null) {
            return false;
        }
        return unavailableSkuIdMap.computeIfAbsent(spuId, this::unavailableSkuIdSet).contains(row.getSkuId());
    }

    /**
     * 查询商品不可售 SKU 主键集合
     *
     * @param spuId 商品主键
     * @return 不可售 SKU 主键集合, 空集表示无不可售 SKU 或未取到数据
     */
    private Set<Long> unavailableSkuIdSet(Long spuId) {
        List<ApiSkuVO> skuList = goodsApi.skuList(spuId);
        if (CollUtil.isEmpty(skuList)) {
            return Collections.emptySet();
        }
        return skuList.stream()
                .filter(sku -> sku.getId() != null && !isAvailableSku(sku))
                .map(ApiSkuVO::getId)
                .collect(Collectors.toSet());
    }

    /**
     * 判断外部 SKU 是否可售
     *
     * @param sku 外部 SKU
     * @return 销售状态为空或为可售时返回 true
     */
    private boolean isAvailableSku(ApiSkuVO sku) {
        return sku.getSalesStatus() != PalletGoodsEnum.OutState.OFF_SHELF;
    }

    /**
     * 过滤不可售 SKU 铺货行, 保留商品级行与可售 SKU 行
     *
     * @param rows 铺货行
     * @return 可参与上架的铺货行
     */
    private List<StoreGoodsDTO> filterAvailableRows(List<StoreGoodsDTO> rows) {
        if (CollUtil.isEmpty(rows)) {
            return rows;
        }
        Set<Long> unavailableSkuIds = unavailableSkuIdSet(resolveSpuId(rows.get(0), rows));
        return rows.stream()
                .filter(row -> StoreGoodsEnum.Type.SPU == row.getDataType()
                        || (row.getSkuId() != null && !unavailableSkuIds.contains(row.getSkuId())))
                .toList();
    }

    /**
     * 判断铺货行是否与本次上架的父行属于同一 SPU/门店
     *
     * <p>兼容旧数据 SKU 行 {@code spu_id} 为空、{@code goods_id} 指向父行主键或 SPU 主键的结构。</p>
     *
     * @param row         待判定铺货行
     * @param spuRow      本次父行
     * @param parentSpuId 父行商品主键
     * @return 同范围返回 true
     */
    private static boolean isSameListingScope(StoreGoodsDTO row, StoreGoodsDTO spuRow, Long parentSpuId) {
        if (!Objects.equals(row.getStoreId(), spuRow.getStoreId())) {
            return false;
        }
        if (row == spuRow) {
            return true;
        }
        if (row.getSpuId() != null) {
            return Objects.equals(row.getSpuId(), parentSpuId);
        }
        if (StoreGoodsEnum.Type.SKU == row.getDataType()) {
            return Objects.equals(row.getGoodsId(), spuRow.getId())
                    || Objects.equals(row.getGoodsId(), parentSpuId);
        }
        return Objects.equals(row.getId(), spuRow.getId());
    }

    /**
     * 上架前校验售价不低于采购价
     *
     * <p>按渠道/门店/商品范围回查全部铺货行, 逐 SKU 比较 {@code sellPrice >= supplierPrice};
     * 无 SKU 行时按商品级父行兜底。{@code submittedSellPrices} 用于本请求同时提交了新售价的场景,
     * 按铺货行主键覆盖库内旧价后再比较。</p>
     *
     * @param rows                 本次上架的铺货行
     * @param submittedSellPrices  本次提交的新售价, key 为铺货行主键
     */
    private void validateListingPurchasePrice(List<StoreGoodsDTO> rows, Map<Long, Money> submittedSellPrices) {
        Map<String, List<StoreGoodsDTO>> scopeRows = new LinkedHashMap<>();
        for (StoreGoodsDTO row : rows) {
            Long spuId = resolveSpuId(row, rows);
            if (spuId == null) {
                continue;
            }
            String scopeKey = row.getChannelId() + ":" + row.getStoreId() + ":" + spuId;
            scopeRows.computeIfAbsent(scopeKey, key -> loadListingScopeRows(row, spuId));
        }
        for (List<StoreGoodsDTO> scope : scopeRows.values()) {
            Long scopeSpuId = resolveSpuId(scope.get(0), scope);
            Set<Long> unavailableSkuIds = scopeSpuId == null ? Collections.emptySet() : unavailableSkuIdSet(scopeSpuId);
            List<StoreGoodsDTO> skuRows = scope.stream()
                    .filter(row -> StoreGoodsEnum.Type.SKU == row.getDataType())
                    .filter(row -> row.getSkuId() != null && !unavailableSkuIds.contains(row.getSkuId()))
                    .toList();
            if (CollUtil.isNotEmpty(skuRows)) {
                skuRows.forEach(row -> validateListingPrice(row, submittedSellPrices));
                continue;
            }
            scope.stream()
                    .filter(row -> StoreGoodsEnum.Type.SPU == row.getDataType())
                    .forEach(row -> validateListingPrice(row, submittedSellPrices));
        }
    }

    /**
     * 回查上架售价校验范围: 优先库内全部铺货行, 查不到时退化为本次入参
     *
     * @param row   本次上架的铺货行
     * @param spuId 商品主键
     * @return 该范围下的铺货行
     */
    private List<StoreGoodsDTO> loadListingScopeRows(StoreGoodsDTO row, Long spuId) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setSpuId(spuId);
        if (row.getChannelId() != null) {
            query.setChannelId(row.getChannelId());
        }
        if (row.getStoreId() != null) {
            query.setStoreId(row.getStoreId());
        }
        List<StoreGoodsDTO> scopeRows = storeGoodsRepository.queryDistributionsList(query);
        return CollUtil.isEmpty(scopeRows) ? List.of(row) : scopeRows;
    }

    /**
     * 校验单行售价不低于采购价快照
     *
     * @param row                铺货行
     * @param submittedSellPrices 本次提交的新售价, key 为铺货行主键
     */
    private static void validateListingPrice(StoreGoodsDTO row, Map<Long, Money> submittedSellPrices) {
        Money sellPrice = row.getId() == null ? row.getSellPrice()
                : submittedSellPrices.getOrDefault(row.getId(), row.getSellPrice());
        Money supplierPrice = row.getSupplierPrice();
        ThrowsException.isTrue(Money.isNull(supplierPrice) || !supplierPrice.greaterThanZero(),
                StoreErrorCode.PURCHASE_PRICE_INVALID);
        ThrowsException.isTrue(Money.isNull(sellPrice) || sellPrice.smallerThan(supplierPrice),
                StoreErrorCode.SELL_PRICE_BELOW_PURCHASE);
    }

    /**
     * 批量查询铺货行关联商品的在售状态
     *
     * @param rows 铺货行
     * @return 商品ID -> 商品状态; 查不到的商品不在 map 中
     */
    private Map<Long, SpuEnum.State> querySpuStateMap(List<StoreGoodsDTO> rows) {
        List<Long> spuIds = rows.stream()
                .map(row -> resolveSpuId(row, rows))
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, SpuEnum.State> spuStateMap = new HashMap<>(spuIds.size());
        if (spuIds.isEmpty()) {
            return spuStateMap;
        }
        List<ApiSpuVO> spuList = goodsApi.spuList(spuIds);
        if (CollUtil.isEmpty(spuList)) {
            return spuStateMap;
        }
        for (ApiSpuVO spu : spuList) {
            if (spu != null && spu.getId() != null) {
                spuStateMap.put(spu.getId(), spu.getState());
            }
        }
        return spuStateMap;
    }

    /**
     * 取铺货行关联的商品ID
     *
     * @param row 铺货行
     * @return 商品ID, 缺失时返回 null
     */
    private static Long resolveSpuId(StoreGoodsDTO row) {
        return row.getSpuId() != null ? row.getSpuId() : row.getGoodsId();
    }

    /**
     * 解析商品ID, 兼容旧数据 SKU 行 goodsId 指向父行主键
     *
     * @param row       铺货行
     * @param scopeRows 同一批铺货行
     * @return 商品ID, 无法解析返回 null
     */
    private static Long resolveSpuId(StoreGoodsDTO row, List<StoreGoodsDTO> scopeRows) {
        if (row == null) {
            return null;
        }
        if (row.getSpuId() != null) {
            return row.getSpuId();
        }
        Long goodsId = row.getGoodsId();
        if (goodsId == null) {
            return null;
        }
        Long parentSpuId = scopeRows.stream()
                .filter(it -> StoreGoodsEnum.Type.SPU == it.getDataType() && Objects.equals(it.getId(), goodsId))
                .map(StoreGoodsDTO::getSpuId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        return parentSpuId != null ? parentSpuId : goodsId;
    }

    /**
     * 取本次提交的目标上下架状态
     *
     * <p>优先父行请求项所带状态, 父行未传时回落到首个已传状态的行</p>
     *
     * @param updateReqs 更新请求列表
     * @param spuRowId   父行铺货记录主键
     * @return 目标状态, 全部未传时为 null
     */
    private static StoreGoodsEnum.State resolveGoodsState(List<DistributionsUpdateReq> updateReqs, Long spuRowId) {
        StoreGoodsEnum.State spuState = updateReqs.stream()
                .filter(it -> Objects.equals(spuRowId, it.getId()))
                .map(DistributionsUpdateReq::getGoodsState)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        if (spuState != null) {
            return spuState;
        }
        return updateReqs.stream()
                .map(DistributionsUpdateReq::getGoodsState)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    /**
     * 构造选品无效业务异常
     *
     * @return 选品无效异常
     */
    private static BusinessException invalidDistributionException() {
        return new BusinessException(BaseErrorCode.PARAM, "选品无效或错误的状态");
    }

    @Override
    public Page<StoreGoodsRes> queryDistributions(StoreGoodsQuery query) {
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setCategoryIdList(fillCategorySubtree(query.getCategoryIdList()));
        if (CollUtil.isNotEmpty(query.getSupplierIdList())) {
            // 供应商ID不在铺货行上: 先换为商品ID集合再过滤, 换后清空避免下漏到仓储层
            List<Long> spuIdList = resolveSupplierSpuIds(query.getSupplierIdList(), query.getSpuIdList());
            query.setSupplierIdList(null);
            if (CollUtil.isEmpty(spuIdList)) {
                return new Page<>();
            }
            query.setSpuIdList(spuIdList);
        }
        Page<StoreGoodsDTO> page = storeGoodsRepository.page(query);

        // StoreName和skuIds
        Page<StoreGoodsRes> resPage = TransferUtils.transferPage(page, StoreGoodsRes.class);
        // 回填渠道商名称 (channelId 由 DTO 同名拷贝, 批量一次 RPC)
        List<Long> channelIdList = resPage.getRecords().stream()
                .map(StoreGoodsRes::getChannelId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        Map<Long, AccountInfo> channelInfoMap = accountApi.queryChannel(channelIdList);
        resPage.getRecords().forEach(res -> res.setChannel(channelInfoMap.get(res.getChannelId())));

        // 回填品牌/分类信息 (brandId/brandName/categoryId/categoryName 取自 SPU, 批量一次 RPC)
        List<Long> spuIdList = resPage.getRecords().stream()
                .map(StoreGoodsRes::getSpuId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, ApiSpuVO> spuMap = goodsApi.spuList(spuIdList).stream()
                .collect(Collectors.toMap(ApiSpuVO::getId, spu -> spu, (a, b) -> a));
        resPage.getRecords().forEach(res -> {
            ApiSpuVO spu = spuMap.get(res.getSpuId());
            if (spu == null) {
                return;
            }
            res.setBrandId(spu.getBrandId());
            res.setBrandName(spu.getBrandName());
            res.setCategoryId(spu.getCategoryId());
            res.setCategoryName(spu.getCategoryName());
            res.setSpuState(spu.getState());
        });

        // 回填供应商展示信息 (accountId 取自 SPU 归属供应商, 批量一次 RPC)
        List<Long> supplierIdList = spuMap.values().stream()
                .map(ApiSpuVO::getAccountId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, AccountInfo> supplierInfoMap = CollUtil.isEmpty(supplierIdList)
                ? Map.of() : accountApi.querySupplierByIds(supplierIdList);
        resPage.getRecords().forEach(res -> {
            ApiSpuVO spu = spuMap.get(res.getSpuId());
            if (spu == null || spu.getAccountId() == null) {
                return;
            }
            res.setSupplierId(spu.getAccountId());
            res.setSupplier(supplierInfoMap.get(spu.getAccountId()));
        });

        // 回填 SKU 库存（SPU 粒度：所有 SKU stock 求和；会订货等三方货盘 stock 为 null 不汇总）
        List<ApiSkuVO> allSkus = goodsApi.skuListBySpuIds(spuIdList);
        Map<Long, Integer> spuStockMap = allSkus.stream()
                .filter(sku -> sku.getStock() != null)
                .collect(Collectors.groupingBy(
                        ApiSkuVO::getSpuId,
                        Collectors.summingInt(ApiSkuVO::getStock)));
        resPage.getRecords().forEach(res -> {
            Integer total = spuStockMap.get(res.getSpuId());
            if (total != null) {
                res.setStock(total);
            }
        });

        return resPage;
    }

    /**
     * 解析供应商ID过滤条件为商品ID集合
     *
     * <p>供应商账号ID → 商品ID, 与入参已有的商品ID集合取交集
     * (两个条件同时传时按 AND 收敛)</p>
     *
     * @param supplierIdList 供应商账号ID集合
     * @param existSpuIdList 查询已带的商品ID集合, 可为 null
     * @return 收敛后的商品ID集合, 无商品时返回空集合
     */
    private List<Long> resolveSupplierSpuIds(List<Long> supplierIdList, List<Long> existSpuIdList) {
        List<Long> spuIdList = goodsApi.spuIdsByAccountIds(supplierIdList);
        if (CollUtil.isEmpty(existSpuIdList)) {
            return spuIdList;
        }
        return spuIdList.stream()
                .filter(Set.copyOf(existSpuIdList)::contains)
                .distinct()
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void goodsDistribution(Long channelId, Long goodsId) {
        List<DistributionGoodsInfoVO> infos = marketDistribution(channelId, goodsId);
        Long distributionId = saveDistributions(channelId, goodsId, onSaleSpu(goodsId).getCode(), infos);
        if (distributionId != null) {
            // 仅新落商品级行投递选品事件(上链): 重复铺货同铺货行不重复上链
            storeEventApi.goodsDistributed(distributionId, channelId, LocalDateTime.now());
        }
    }

    private List<DistributionGoodsInfoVO> marketDistribution(Long channelId, Long spuId) {
        List<DistributionGoodsInfoVO> infos = marketApi.queryGoodsDistribution(channelId, spuId);
        ThrowsException.isTrue(CollUtil.isEmpty(infos), MarketErrorCode.NOT_EXIST_OR_STATE_ERROR);
        return infos;
    }

    private ApiSpuVO onSaleSpu(Long spuId) {
        ApiSpuVO spu = goodsApi.spu(spuId);
        ThrowsException.isTrue(spu == null || SpuEnum.State.SALE != spu.getState(), SpuErrorCode.GOODS_OFF_SHELF);
        return spu;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void goodsDistributionZeroProfit(Long channelId, Long spuId, Money purchasePrice) {
        goodsDistributionZeroProfit(channelId, spuId, purchasePrice, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void goodsDistributionZeroProfit(Long channelId, Long spuId, Money purchasePrice,
                                            Map<Long, Money> skuPurchasePrices) {
        if (purchasePrice != null) {
            validateSellPrice(purchasePrice);
        }
        List<DistributionGoodsInfoVO> infos = marketDistribution(channelId, spuId);
        ApiSpuVO spu = onSaleSpu(spuId);
        Long marketId = infos.getFirst().getMarketId();
        ThrowsException.isTrue(marketId == null || marketId <= 0
                || infos.stream().anyMatch(info -> !marketId.equals(info.getMarketId())),
                MarketErrorCode.NOT_EXIST_OR_STATE_ERROR);
        List<StoreGoodsDTO> rows = buildDistributionRows(channelId, spuId, spu.getCode(), infos);
        boolean pricedBySku = skuPurchasePrices != null && !skuPurchasePrices.isEmpty();
        Money parentPrice = purchasePrice;
        if (pricedBySku && parentPrice == null) {
            parentPrice = rows.stream()
                    .filter(row -> row.getDataType() == StoreGoodsEnum.Type.SKU)
                    .map(row -> skuPurchasePrices.get(row.getSkuId()))
                    .filter(Objects::nonNull)
                    .min(Comparator.naturalOrder())
                    .orElse(null);
        }
        for (StoreGoodsDTO row : rows) {
            Money price = parentPrice;
            if (pricedBySku && row.getDataType() == StoreGoodsEnum.Type.SKU) {
                price = skuPurchasePrices.get(row.getSkuId());
            } else if (!pricedBySku && purchasePrice == null) {
                price = row.getSupplierPrice();
            }
            validateSellPrice(price);
            row.setSupplierPrice(price);
            row.setSellPrice(price);
            row.setUpTime(null);
        }

        List<StoreGoodsDTO> existing = channelDistributions(channelId, spuId);
        if (CollUtil.isEmpty(existing)) {
            saveNewDistributions(channelId, spuId, rows);
            return;
        }
        StoreGoodsDTO parent = CollUtil.findOne(existing, StoreGoodsDomainImpl::isPurchaseParent);
        if (parent == null || existing.stream().anyMatch(row ->
                !parent.getId().equals(row.getGoodsId()) || !isPurchaseVoucher(row))) {
            throw invalidDistributionException();
        }
        Map<String, StoreGoodsDTO> stored = existing.stream()
                .collect(Collectors.toMap(StoreGoodsDomainImpl::distributionKey, row -> row));
        List<StoreGoodsDTO> missing = new ArrayList<>();
        for (StoreGoodsDTO row : rows) {
            StoreGoodsDTO current = stored.get(distributionKey(row));
            if (current != null) {
                refreshPurchasePrice(current, row);
            } else if (row.getDataType() == StoreGoodsEnum.Type.SKU) {
                row.setGoodsId(parent.getId());
                missing.add(row);
            }
        }
        if (!missing.isEmpty()) {
            storeGoodsRepository.batchSave(missing);
        }
    }

    @Override
    public List<Long> purchaseVoucherSpuIds(Long channelId, List<Long> spuIds) {
        if (channelId == null || CollUtil.isEmpty(spuIds)) {
            return List.of();
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setChannelId(channelId);
        query.setStoreId(channelId);
        query.setSpuIdList(spuIds);
        query.setDataType(StoreGoodsEnum.Type.SPU);
        return storeGoodsRepository.queryDistributionsList(query).stream()
                .filter(StoreGoodsDomainImpl::isPurchaseParent)
                .filter(row -> row.getMarketId() != null && row.getMarketId() > 0)
                .map(StoreGoodsDTO::getSpuId).distinct().toList();
    }

    /** 样板店复制也可能是待上架且平价，但其父行保留源店的 goodsId */
    private static boolean isPurchaseParent(StoreGoodsDTO row) {
        return row.getDataType() == StoreGoodsEnum.Type.SPU && isPurchaseVoucher(row)
                && row.getId().equals(row.getGoodsId()) && row.getChannelId() != null
                && row.getChannelId().equals(row.getStoreId());
    }

    /** 仅允许从未上架、未被门店另行定价的待上架采购行 */
    private static boolean isPurchaseVoucher(StoreGoodsDTO row) {
        return row.getState() == StoreGoodsEnum.State.UNLISTED
                && row.getSubState() == StoreGoodsEnum.SubState.PENDING_LISTING
                && row.getSource() == StoreGoodsEnum.Source.GOODS_DISTRIBUTION
                && row.getUpTime() == null && row.getId() != null
                && !Money.isNull(row.getSellPrice()) && row.getSellPrice().greaterThanZero()
                && row.getSellPrice().equals(row.getSupplierPrice());
    }

    private void refreshPurchasePrice(StoreGoodsDTO current, StoreGoodsDTO desired) {
        Money previous = current.getSellPrice();
        if (previous.equals(desired.getSellPrice()) && Objects.equals(current.getMarketId(), desired.getMarketId())) {
            return;
        }
        // 并发上架、禁售或门店改价后，不得把旧快照写回商城
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setId(current.getId());
        query.setMarketId(current.getMarketId());
        query.setState(StoreGoodsEnum.State.UNLISTED);
        query.setSubState(StoreGoodsEnum.SubState.PENDING_LISTING);
        query.setSellPrice(new Money[]{previous, previous});
        query.setSupplierPrice(new Money[]{previous, previous});
        StoreGoodsDTO update = new StoreGoodsDTO();
        update.setSupplierPrice(desired.getSupplierPrice());
        update.setSellPrice(desired.getSellPrice());
        update.setMarketId(desired.getMarketId());
        if (storeGoodsRepository.update(update, query) != 1) {
            throw invalidDistributionException();
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>样式发布已由模板作者选定商品, 不受目标渠道商选品范围约束: 直接以商品主数据
     * 构建铺货快照; 商品主数据不存在时跳过, 由其余商品继续发布</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void goodsDistributionIgnoreScope(Long channelId, Long spuId) {
        if (channelId == null || spuId == null) {
            return;
        }
        ApiSpuVO spu = goodsApi.spu(spuId);
        if (spu == null) {
            log.warn("样式选品跳过: 商品不存在, channelId={}, spuId={}", channelId, spuId);
            return;
        }
        List<ApiSkuVO> skuList = goodsApi.skuList(spuId);
        List<DistributionGoodsInfoVO> distributionGoodsInfos = new ArrayList<>(
                (skuList == null ? 0 : skuList.size()) + 1);
        distributionGoodsInfos.add(buildDistributionInfo(spu, 0L, null));
        if (skuList != null) {
            for (ApiSkuVO sku : skuList) {
                distributionGoodsInfos.add(buildDistributionInfo(spu, sku.getId(), sku));
            }
        }
        saveDistributions(channelId, spuId, spu.getCode(), distributionGoodsInfos);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Long> querySpuIdsByGoodsIds(Long channelId, List<Long> goodsIdList) {
        if (channelId == null || CollUtil.isEmpty(goodsIdList)) {
            return Collections.emptyList();
        }
        List<Long> goodsIds = goodsIdList.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(goodsIds)) {
            return Collections.emptyList();
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.resetQueryList();
        query.setChannelId(channelId);
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setGoodsIds(goodsIds);
        return storeGoodsRepository.queryDistributionsList(query).stream()
                .map(StoreGoodsDomainImpl::resolveSpuId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * 以商品主数据构建铺货快照
     *
     * @param spu   商品
     * @param skuId 规格ID, 商品级行为 0
     * @param sku   规格, 商品级行为 null
     * @return 铺货快照
     */
    private static DistributionGoodsInfoVO buildDistributionInfo(ApiSpuVO spu, Long skuId, ApiSkuVO sku) {
        DistributionGoodsInfoVO info = new DistributionGoodsInfoVO();
        info.setName(spu.getName());
        info.setImg(spu.getImg());
        info.setTitle(spu.getTitle());
        info.setDeliverTimeType(spu.getDeliverTimeType());
        info.setMaxDeliverDay(spu.getMaxDeliverDay());
        info.setSpuId(spu.getId());
        info.setSkuId(skuId);
        info.setCategoryId(spu.getCategoryId());
        info.setSellPrice(sku == null ? spu.getSalePrice() : sku.getSalePrice());
        info.setUnitPrice(sku == null ? spu.getUnitPrice() : sku.getUnitPrice());
        info.setSource(StoreGoodsEnum.Source.GOODS_DISTRIBUTION);
        return info;
    }

    /**
     * 按铺货快照保存 SPU/SKU 行
     *
     * @param channelId              渠道商账号ID, 同时作为门店ID
     * @param goodsId                商品ID
     * @param spuCode                商品编码
     * @param distributionGoodsInfos 铺货快照
     * @return 本次新落商品级行主键 (即后续上链 bizNo); 无新商品级行(全量重复或仅补 SKU 行)返回 null
     */
    private Long saveDistributions(Long channelId, Long goodsId, String spuCode,
                                   List<DistributionGoodsInfoVO> distributionGoodsInfos) {
        List<StoreGoodsDTO> rows = buildDistributionRows(channelId, goodsId, spuCode, distributionGoodsInfos);
        List<StoreGoodsDTO> newRows = filterDuplicated(rows, channelId, goodsId);
        return saveNewDistributions(channelId, goodsId, newRows);
    }

    private List<StoreGoodsDTO> buildDistributionRows(Long channelId, Long goodsId, String spuCode,
                                                      List<DistributionGoodsInfoVO> distributionGoodsInfos) {
        Set<Long> unavailableSkuIds = unavailableSkuIdSet(goodsId);
        Long newGoodsId = SnowflakeGenerator.getSnowflakeId();
        List<StoreGoodsDTO> storeGoodsList = new ArrayList<>();
        for (DistributionGoodsInfoVO x : distributionGoodsInfos) {
            if (x.getSkuId() != 0 && unavailableSkuIds.contains(x.getSkuId())) {
                continue;
            }
            StoreGoodsEnum.Type type = x.getSkuId() == 0 ? StoreGoodsEnum.Type.SPU : StoreGoodsEnum.Type.SKU;
            StoreGoodsDTO dto = TransferUtils.transfer(x, StoreGoodsDTO::new);
            storeGoodsList.add(dto);
            dto.setDataType(type);
            dto.setGoodsId(newGoodsId);
            if (type == StoreGoodsEnum.Type.SPU) {
                dto.setId(newGoodsId);
            }
            buildStoreGoods(dto, x, channelId, goodsId, spuCode);
        }
        return storeGoodsList;
    }

    private Long saveNewDistributions(Long channelId, Long goodsId, List<StoreGoodsDTO> newStoreGoodsList) {
        if (CollUtil.isEmpty(newStoreGoodsList)) {
            return null;
        }
        StoreGoodsDTO spuRow = CollUtil.findOne(newStoreGoodsList,
                it -> StoreGoodsEnum.Type.SPU == it.getDataType());
        Long newSpuRowId = spuRow == null ? null : storeGoodsRepository.save(spuRow).getId();
        Long storeSpuId = spuRow == null ? queryStoreSpuId(channelId, goodsId) : newSpuRowId;
        List<StoreGoodsDTO> skuRows = newStoreGoodsList.stream()
                .filter(it -> StoreGoodsEnum.Type.SKU == it.getDataType())
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(skuRows)) {
            return newSpuRowId;
        }
        ThrowsException.isTrue(storeSpuId == null, BaseErrorCode.NODATA.getCode(), "商品级铺货记录不存在");
        skuRows.forEach(it -> it.setGoodsId(storeSpuId));
        storeGoodsRepository.batchSave(skuRows);
        return newSpuRowId;
    }

    /**
     * 查询渠道商已有的商品级铺货记录主键
     *
     * @param channelId 渠道商账号ID
     * @param spuId     商品ID
     * @return 铺货记录主键, 不存在返回 null
     */
    private Long queryStoreSpuId(Long channelId, Long spuId) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setChannelId(channelId);
        query.setStoreId(channelId);
        query.setSpuId(spuId);
        query.setDataType(StoreGoodsEnum.Type.SPU);
        StoreGoodsDTO spuRow = storeGoodsRepository.detail(query);
        return spuRow == null ? null : spuRow.getId();
    }

    /**
     * 过滤已铺货的数据
     *
     * @param storeGoodsList 待保存的铺货数据
     * @param channelId      渠道商账号ID, 同时作为铺货数据的 storeId
     * @param goodsId        商品ID
     * @return 未铺货过的数据, 可能为空列表
     */
    private List<StoreGoodsDTO> filterDuplicated(List<StoreGoodsDTO> storeGoodsList, Long channelId, Long goodsId) {
        List<StoreGoodsDTO> existList = channelDistributions(channelId, goodsId);
        if (CollUtil.isEmpty(existList)) {
            return storeGoodsList;
        }
        Set<String> existKeys = existList.stream()
                .map(StoreGoodsDomainImpl::distributionKey)
                .collect(java.util.stream.Collectors.toSet());
        return storeGoodsList.stream()
                .filter(x -> !existKeys.contains(distributionKey(x)))
                .collect(java.util.stream.Collectors.toList());
    }

    private List<StoreGoodsDTO> channelDistributions(Long channelId, Long spuId) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setSpuId(spuId);
        query.setChannelId(channelId);
        query.setStoreId(channelId);
        return storeGoodsRepository.queryDistributionsList(query);
    }

    /**
     * 铺货数据唯一键
     *
     * @param storeGoods 铺货数据
     * @return spuId+skuId+dataType+storeId 拼接的判重键
     */
    private static String distributionKey(StoreGoodsDTO storeGoods) {
        return storeGoods.getSpuId() + ":" + storeGoods.getSkuId() + ":" + storeGoods.getDataType() + ":" + storeGoods.getStoreId();
    }

    @Override
    public List<StoreGoodsDTO> getDistributionDetailList(Long channelId, Long goodsId, boolean isSpu) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setChannelId(channelId);
        query.setGoodsId(goodsId);
        if (isSpu) {
            query.setDataType(StoreGoodsEnum.Type.SPU);
        } else {
            query.setDataType(StoreGoodsEnum.Type.SKU);
        }
        return storeGoodsRepository.queryDistributionsList(query);
    }

    /**
     * {@inheritDoc}
     *
     * <p>入参形态: 批量 {@link GoodsStateAlterReq#getIdList()} 按铺货记录主键一次条件更新;
     * 单条 {@link GoodsStateAlterReq#getGoodsId()} 保留兼容。两种入参走同一套状态校验。
     * 空入参与非法状态码均显式报错, 不再静默成功。</p>
     *
     * <p>上架守卫(F2): ①渠道商须已购买门店; ②父行平台下架/平台门店下架拒绝; ③商品须在售;
     * ④销售价须为正; ⑤刷新上架时间。</p>
     *
     * <p>状态联动(F3): 状态真正发生变化时才触发商品位扣减/返还与收藏有效性联动
     * (见 {@link #notifyStateChange}); 重复置同一态不重复扣位。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void alterGoodsState(GoodsStateAlterReq req) {
        StoreGoodsEnum.State goodsState = StoreGoodsEnum.State.getState(req.getState());
        ThrowsException.isTrue(goodsState == null, BaseErrorCode.PARAM, "商品状态无效");
        // 批量入参优先: 前端铺货列表批量上下架只传 idList
        if (CollUtil.isNotEmpty(req.getIdList())) {
            alterGoodsStateByIdList(req, goodsState);
            return;
        }
        ThrowsException.isTrue(req.getGoodsId() == null, BaseErrorCode.PARAM, "商品ID不能为空");
        alterGoodsStateByGoodsId(req, goodsState);
    }

    /**
     * 按铺货记录主键批量置态
     *
     * @param req        上下架入参
     * @param goodsState 目标状态
     */
    private void alterGoodsStateByIdList(GoodsStateAlterReq req, StoreGoodsEnum.State goodsState) {
        List<Long> idList = req.getIdList().stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        ThrowsException.isTrue(idList.isEmpty(), BaseErrorCode.PARAM, "铺货记录ID不能为空");
        List<StoreGoodsDTO> dbRows = storeGoodsRepository.queryDistributionsByIds(req.getChannelId(), idList);
        ThrowsException.isTrue(dbRows == null || dbRows.size() != idList.size(), BaseErrorCode.NODATA.getCode(), "商品不存在");
        List<StoreGoodsDTO> effectiveRows = dbRows;
        if (StoreGoodsEnum.State.LISTED == goodsState) {
            validateStorePurchased(req.getChannelId());
            Map<Long, Set<Long>> unavailableSkuIdMap = new HashMap<>();
            effectiveRows = dbRows.stream()
                    .filter(row -> {
                        if (StoreGoodsEnum.Type.SKU != row.getDataType() || row.getSkuId() == null) {
                            return true;
                        }
                        Long spuId = resolveSpuId(row, dbRows);
                        return spuId == null
                                || !unavailableSkuIdMap.computeIfAbsent(spuId, this::unavailableSkuIdSet)
                                .contains(row.getSkuId());
                    })
                    .toList();
            ThrowsException.isTrue(CollUtil.isEmpty(effectiveRows), StoreErrorCode.SKU_NOT_AVAILABLE);
            validateBeforeListing(effectiveRows);
            for (StoreGoodsDTO row : effectiveRows) {
                validateSellPrice(row.getSellPrice());
            }
            validateListingPurchasePrice(effectiveRows, Collections.emptyMap());
        }
        if (StoreGoodsEnum.State.UNLISTED == goodsState) {
            // 平台禁售原因不可被渠道商下架动作覆盖
            effectiveRows = dbRows.stream()
                    .filter(row -> row.getSubState() == null || row.getSubState().isCanList())
                    .toList();
            if (CollUtil.isEmpty(effectiveRows)) {
                return;
            }
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setIdList(effectiveRows.stream().map(StoreGoodsDTO::getId).toList());
        query.setChannelId(req.getChannelId());
        persistStateAlter(goodsState, req.getChannelId(), effectiveRows, query);
    }

    /**
     * 按商品ID兼容单条置态
     *
     * <p>更新范围为该渠道商(可选门店)下该商品的全部铺货行(商品级 + 规格级),
     * 上架守卫取商品级父行判定</p>
     *
     * @param req        上下架入参
     * @param goodsState 目标状态
     */
    private void alterGoodsStateByGoodsId(GoodsStateAlterReq req, StoreGoodsEnum.State goodsState) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setGoodsId(req.getGoodsId());
        query.setChannelId(req.getChannelId());
        query.setStoreId(req.getStoreId());
        List<StoreGoodsDTO> dbRows = storeGoodsRepository.queryDistributionsList(query);
        ThrowsException.isTrue(CollUtil.isEmpty(dbRows), BaseErrorCode.NODATA.getCode(), "商品不存在");
        List<StoreGoodsDTO> effectiveRows = dbRows;
        if (StoreGoodsEnum.State.LISTED == goodsState) {
            // 按商品上架只上架商品级行与可售 SKU 行, 不可售 SKU 行保持平台下架
            effectiveRows = filterAvailableRows(dbRows);
            StoreGoodsDTO parentRow = CollUtil.findOne(effectiveRows, it -> StoreGoodsEnum.Type.SPU == it.getDataType());
            ThrowsException.isTrue(parentRow == null, BaseErrorCode.NODATA.getCode(), "商品不存在");
            validateStorePurchased(req.getChannelId());
            // 平台下架/平台门店下架: 父行与本次范围内任一行命中都拒绝, 不留"规格行可上架"的旁路
            validateBeforeListing(effectiveRows);
            validateSellPrice(parentRow.getSellPrice());
            validateListingPurchasePrice(effectiveRows, Collections.emptyMap());
        }
        if (StoreGoodsEnum.State.UNLISTED == goodsState) {
            // 平台禁售原因不可被渠道商下架动作覆盖
            effectiveRows = dbRows.stream()
                    .filter(row -> row.getSubState() == null || row.getSubState().isCanList())
                    .toList();
            if (CollUtil.isEmpty(effectiveRows)) {
                return;
            }
        }
        StoreGoodsQuery effectiveQuery = new StoreGoodsQuery();
        effectiveQuery.setIdList(effectiveRows.stream().map(StoreGoodsDTO::getId).toList());
        effectiveQuery.setChannelId(req.getChannelId());
        persistStateAlter(goodsState, req.getChannelId(), effectiveRows, effectiveQuery);
    }

    private void persistStateAlter(StoreGoodsEnum.State target, Long channelId,
                                   List<StoreGoodsDTO> rows, StoreGoodsQuery query) {
        StoreGoodsDTO update = buildStateAlterDto(target);
        int effectRows = storeGoodsRepository.update(update, query);
        if (effectRows > 0 && target == StoreGoodsEnum.State.LISTED) {
            rows.stream()
                    .filter(row -> row.getDataType() == StoreGoodsEnum.Type.SPU && row.getState() != target)
                    .forEach(row -> publishMarketListing(row, update.getUpTime()));
        }
        notifyAfterStateAlter(target, channelId, rows, effectRows);
    }

    /**
     * 状态落库后按需触发上下架联动(商品位 / 收藏)
     *
     * <p>幂等口径: 条件更新未命中任何行(重复置同一态、越权、已删除)直接返回;
     * 回查到的原状态与目标态相同也不通知, 避免重复扣位/返位。</p>
     *
     * @param target     目标状态
     * @param channelId  渠道商账号ID
     * @param dbRows     更新前回查到的铺货行
     * @param effectRows 条件更新影响行数
     */
    private void notifyAfterStateAlter(StoreGoodsEnum.State target, Long channelId,
                                       List<StoreGoodsDTO> dbRows, int effectRows) {
        if (effectRows <= 0 || CollUtil.isEmpty(dbRows)) {
            return;
        }
        StoreGoodsDTO notifyRow = CollUtil.findOne(dbRows, it -> StoreGoodsEnum.Type.SPU == it.getDataType());
        if (notifyRow == null) {
            // 商品位按商品级行扣减, 无商品级行时无法确定扣位键, 不做返位
            return;
        }
        if (notifyRow.getState() == target) {
            return;
        }
        notifyStateChange(PurseEnum.User.getByRole(SecurityUtils.getIdentity()), target, channelId, notifyRow.getId(), resolveSpuId(notifyRow));
    }

    /**
     * 上下架联动通知(商品位 + 收藏)
     *
     * @param target       目标状态
     * @param channelId    渠道商账号ID, 为空时不动作品位
     * @param storeGoodsId 铺货记录主键
     * @param spuId        关联商品ID, 仅用于日志定位
     */
    private void notifyStateChange(PurseEnum.User user, StoreGoodsEnum.State target, Long channelId, Long storeGoodsId, Long spuId) {
        if (target == null || storeGoodsId == null) {
            return;
        }
        switch (target) {
            case LISTED -> {
                if (channelId != null) {
                    goodsSeatApi.subChannelGoodsSeat(user, channelId, 1, String.valueOf(storeGoodsId));
                }
                userCollectionApi.validUserCollection(List.of(storeGoodsId), Boolean.TRUE);
                log.info("铺货上架联动: channelId={}, storeGoodsId={}, spuId={}, 扣1商品位+收藏置有效",
                        channelId, storeGoodsId, spuId);
            }
            case UNLISTED -> {
                if (channelId != null) {
                    goodsSeatApi.addChannelGoodsSeat(user, channelId, 1, String.valueOf(storeGoodsId));
                }
                userCollectionApi.validUserCollection(List.of(storeGoodsId), Boolean.FALSE);

                // 下架联动：下架关联的营销视频
                StoreGoodsQuery goodsQuery = new StoreGoodsQuery();
                goodsQuery.setId(storeGoodsId);
                StoreGoodsDTO storeGoods = storeGoodsRepository.detail(goodsQuery);
                if (storeGoods != null && storeGoods.getVideoId() != null) {
                    try {
                        contentApi.offlineGoodsVideo(storeGoods.getVideoId());
                        log.info("下架联动营销视频: storeGoodsId={}, videoId={}", storeGoodsId, storeGoods.getVideoId());
                    } catch (Exception e) {
                        log.error("下架联动营销视频失败: storeGoodsId={}, videoId={}, error={}",
                                storeGoodsId, storeGoods.getVideoId(), e.getMessage(), e);
                    }
                }

                log.info("铺货下架联动: channelId={}, storeGoodsId={}, spuId={}, 返1商品位+收藏置失效",
                        channelId, storeGoodsId, spuId);
            }
            default -> {
                // 无其它上下架状态
            }
        }
    }

    /**
     * 组装上下架状态更新对象
     *
     * <p>上架时同时刷新上架时间, 下架不动上架时间</p>
     *
     * @param goodsState 目标状态
     * @return 待更新字段对象
     */
    private static StoreGoodsDTO buildStateAlterDto(StoreGoodsEnum.State goodsState) {
        StoreGoodsDTO dto = new StoreGoodsDTO();
        dto.setState(goodsState);
        dto.setSubState(goodsState == StoreGoodsEnum.State.LISTED
                ? StoreGoodsEnum.SubState.NONE : StoreGoodsEnum.SubState.CHANNEL_UNLISTED);
        if (StoreGoodsEnum.State.LISTED == goodsState) {
            dto.setUpTime(LocalDateTime.now());
        }
        return dto;
    }

    private void publishMarketListing(StoreGoodsDTO row, LocalDateTime listedAt) {
        if (row.getMarketId() != null && row.getMarketId() > 0) {
            marketActivityApi.listed(row.getId(), row.getMarketId(), listedAt);
        }
    }

    private void buildStoreGoods(StoreGoodsDTO storeGoods, DistributionGoodsInfoVO distributionGoodsInfoVO,
                                 Long channelId, Long goodsId, String spuCode) {
        storeGoods.setSpuId(goodsId);
        storeGoods.setSpuCode(spuCode);
        // goodsInfo
        StoreGoodsInfo goodsInfo = new StoreGoodsInfo();
        goodsInfo.setSpuName(distributionGoodsInfoVO.getName());
        goodsInfo.setSpuImg(distributionGoodsInfoVO.getImg());
        goodsInfo.setTitle(distributionGoodsInfoVO.getTitle());
        goodsInfo.setDeliverTimeType(distributionGoodsInfoVO.getDeliverTimeType());
        goodsInfo.setMaxDeliverDay(distributionGoodsInfoVO.getMaxDeliverDay());
        storeGoods.setGoodsInfo(goodsInfo);
        storeGoods.setName(distributionGoodsInfoVO.getName());
        storeGoods.setSpuCategoryId(distributionGoodsInfoVO.getCategoryId());
        storeGoods.setVirtualSaleNum(RandomUtil.randomInt(0, 1001));
        storeGoods.setMarketId(distributionGoodsInfoVO.getMarketId());
        storeGoods.setSource(StoreGoodsEnum.Source.GOODS_DISTRIBUTION);
        storeGoods.setStoreId(channelId);
        storeGoods.setChannelId(channelId);
        storeGoods.setState(StoreGoodsEnum.State.UNLISTED);
        storeGoods.setSubState(StoreGoodsEnum.SubState.PENDING_LISTING);
        storeGoods.setSupplierPrice(distributionGoodsInfoVO.getSellPrice());
        storeGoods.setSellPrice(Money.ZERO);
        storeGoods.setUpTime(LocalDateTime.now());
    }

    @Override
    public void delGoods(Long goodsId) {
        int effectRow = storeGoodsRepository.delGoods(goodsId, SecurityUtils.getAccountId());
        ThrowsException.isTrue(effectRow <= 0, StoreErrorCode.GOODS_NOT_EXIST_OR_NOT_UNLISTED);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDelGoods(List<Long> goodsIdList) {
        if (CollUtil.isEmpty(goodsIdList)) {
            return;
        }
        // 使用Set去重
        Set<Long> goodsIdSet = new HashSet<>(goodsIdList);
        List<Long> uniqueGoodsIdList = new ArrayList<>(goodsIdSet);
        Long accountId = SecurityUtils.getAccountId();

        // 查询符合删除条件的数量
        Long deletableCount = storeGoodsRepository.countDeletableGoods(uniqueGoodsIdList, accountId);

        // 校验数据是否全部存在且符合删除条件
        ThrowsException.isFalse(deletableCount.equals((long) uniqueGoodsIdList.size()), StoreErrorCode.GOODS_NOT_DELETABLE);
        uniqueGoodsIdList.forEach(goodsId -> {
            storeGoodsRepository.delGoods(goodsId, accountId);
        });
    }

    @Override
    public Page<DistributionRandomVO> randomSelectedGoodsPage(DistributionRandomQuery query) {
        query.setCategoryIdList(fillCategorySubtree(query.getCategoryIdList()));
        Page<StoreGoodsDTO> page = storeGoodsRepository.randomSelectedGoodsPage(query);
        List<Long> storeIds = page.getRecords().stream()
                .map(StoreGoodsDTO::getStoreId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> storeNameMap = storeGoodsRepository.mapStoreNames(storeIds);
        return TransferUtils.transferPage(page, DistributionRandomVO.class, (dto, randomVo)-> {
            if (randomVo.getSellNum() == null) {
                randomVo.setSellNum(0);
            }
            StoreGoodsInfo goodsInfo = dto.getGoodsInfo();
            if (goodsInfo != null) {
                randomVo.setImg(goodsInfo.getSpuImg());
            }
            randomVo.setStoreName(storeNameMap.get(randomVo.getStoreId()));
        });
    }

    /**
     * 按入参分类补齐自身与全部下级分类
     *
     * <p>铺货行只存 SPU 的叶子分类, 入参可能是任意层级, 故先展开分类子树再过滤</p>
     *
     * @param categoryId 分类主键, 可为空
     * @return 未传分类或分类有匹配下级时为 true, 分类无匹配下级时为 false
     */
    private List<Long> fillCategorySubtree(List<Long> categoryId) {
        if (categoryId == null) {
            return null;
        }
        return goodsApi.categoryIdListWithDescendants(categoryId);
    }

    @Override
    public List<DistributionCategoryVO> getDistributionGoodsCategory(Long storeId) {
        return storeGoodsRepository.getDistributionGoodsCategory(storeId);
    }

    @Override
    public void recommendationGoods(Long id) {
        storeGoodsRepository.recommendationGoods(id);
    }

    @Override
    public void cancelRecommendationGoods(Long id) {
        storeGoodsRepository.cancelRecommendationGoods(id);
    }

    /**
     * {@inheritDoc}
     *
     * <p>口径(2026-10-23 用户裁决): 平台「门店上架」= <b>解除平台门店禁售</b>, 落点为 {@code UNLISTED}
     * (待上架, 由渠道商自行点上线), 平台不代渠道商上架、不扣商品位、不改收藏有效性;
     * 落库前校验铺货记录存在且商品未被平台下架。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void platformStoreListed(Long id) {
        StoreGoodsDTO row = queryDistributionById(id);
        assertSpuNotPlatformDown(row);
        storeGoodsRepository.platformStoreListed(id);
        // 解除禁售不是真正上架: 不触发商品位/收藏联动
    }

    /**
     * {@inheritDoc}
     *
     * <p>口径: 平台「门店下架」落点为 {@code PLATFORM_STORE_UNLISTED}; 落库前校验铺货记录存在且商品未被平台下架。
     * 下架联动不返商品位, 仅把收藏置失效(状态真正变化时才通知)。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void platformStoreUnlisted(Long id) {
        StoreGoodsDTO row = queryDistributionById(id);
        assertSpuNotPlatformDown(row);
        storeGoodsRepository.platformStoreUnlisted(id);
        // 幂等: 已是平台门店下架时不重复通知; 门店禁售不返商品位, 仅置收藏失效
        if (StoreGoodsEnum.SubState.PLATFORM_STORE_UNLISTED != row.getSubState()) {
            userCollectionApi.validUserCollection(List.of(id), Boolean.FALSE);
        }
    }

    /**
     * 按铺货记录主键回查单行
     *
     * @param id 铺货记录主键
     * @return 铺货行
     */
    private StoreGoodsDTO queryDistributionById(Long id) {
        ThrowsException.isNull(id, BaseErrorCode.PARAM, "铺货记录ID不能为空");
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setId(id);
        StoreGoodsDTO row = storeGoodsRepository.detail(query);
        ThrowsException.isTrue(row == null, BaseErrorCode.NODATA.getCode(), "商品不存在");
        return row;
    }

    /**
     * 校验关联商品未被平台下架
     *
     * <p>商品平台下架后门店侧不允许再做门店上下架操作, 避免把平台下架态覆盖成
     * 渠道商可自行上架的状态</p>
     *
     * @param row 铺货行
     */
    private void assertSpuNotPlatformDown(StoreGoodsDTO row) {
        Long spuId = resolveSpuId(row);
        if (spuId == null) {
            return;
        }
        ApiSpuVO spu = goodsApi.spu(spuId);
        ThrowsException.isTrue(spu != null && SpuEnum.State.PLATFORM_DOWN == spu.getState(), StoreErrorCode.GOODS_PLATFORM_UNLISTED_FOR_STORE);
    }

    @Override
    public List<DistributionGoodsDetailRes> queryRecommendationDistributions() {
        return enrichRecommendList(storeGoodsRepository.queryRecommendationDistributions());
    }

    @Override
    public List<DistributionGoodsDetailRes> queryRecommendationStores() {
        return enrichRecommendList(storeGoodsRepository.queryRecommendationStores());
    }

    /**
     * 推荐铺货/门店列表富化
     *
     * @param list 推荐列表
     * @return 富化后的列表
     */
    private List<DistributionGoodsDetailRes> enrichRecommendList(List<DistributionGoodsDetailRes> list) {
        if (CollUtil.isEmpty(list)) {
            return list;
        }
        list.forEach(item -> {
            if (item.getSellNum() == null) {
                item.setSellNum(0);
            }
        });
        List<Long> storeIds = list.stream()
                .map(DistributionGoodsDetailRes::getStoreId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(java.util.stream.Collectors.toList());
        Map<Long, String> storeNameMap = storeGoodsRepository.mapStoreNames(storeIds);
        list.forEach(item -> item.setStoreName(storeNameMap.get(item.getStoreId())));
        return list;
    }

    /**
     * String → Long 安全转换(非法值返回 null 而不是抛错)
     *
     * @param value 字符串
     * @return Long 值或 null
     */
    private static Long parseLongOrNull(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public List<StoreGoodsRes> queryRandomDistribution(StoreGoodsQuery query) {
        if (CollUtil.isEmpty(query.getStoreIds())) {
            return new ArrayList<>();
        }
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setState(StoreGoodsEnum.State.LISTED);

        List<StoreGoodsDTO> list = storeGoodsRepository.queryRandomStoreGoods(query);

        return TransferUtils.transfers(list, StoreGoodsRes.class);
    }

    @Override
    public StoreGoodsDTO detail(StoreGoodsQuery query) {
        return storeGoodsRepository.detail(query);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public StoreGoodsDTO findById(Long id) {
        return storeGoodsRepository.findById(id);
    }

    @Override
    public List<StoreGoodsDTO> list(StoreGoodsQuery query) {
        query.resetQueryList();
        return storeGoodsRepository.page(query).getRecords();
    }

    @Override
    public DistributionGoodsDetailRes getDistributionGoodsDetail(Long channelId, Long goodsId) {
        List<StoreGoodsDTO> distributionDetailList = getDistributionDetailList(channelId, goodsId, true);
        if (CollectionUtil.isEmpty(distributionDetailList)) {
            return null;
        }
        DistributionGoodsDetailRes response = TransferUtils.transfer(distributionDetailList.get(0), DistributionGoodsDetailRes::new);
        if (response != null) {
            // 字段名不同(state → goodsState)且出参为枚举: 不能依赖同名 Bean 拷贝, 必须显式映射
            response.setGoodsState(distributionDetailList.get(0).getState());
            //查询spu详情
            ApiSpuVO apiSpuVO = goodsApi.spu(response.getSpuId());
            if (apiSpuVO != null) {
                //填充spu详情
                response.setGoodsName(apiSpuVO.getName());
                response.setGoodsPicture(apiSpuVO.getImg());
                response.setBrandName(apiSpuVO.getBrandName());
                response.setCategoryName(apiSpuVO.getCategoryName());
                response.setSaleAttributeList(TransferUtils.transfers(apiSpuVO.getSaleAttributeList(), DistributionGoodsDetailRes.Attribute::new));
                response.setParamAttributeList(TransferUtils.transfers(apiSpuVO.getParamAttributeList(), DistributionGoodsDetailRes.Attribute::new));
                response.setDetail(apiSpuVO.getDetail());
                response.setFreightTemplateId(apiSpuVO.getFreightTemplateId());
                response.setFreightTemplate(apiSpuVO.getFreightTemplate());
                response.setDeliverTimeType(apiSpuVO.getDeliverTimeType());
                response.setMaxDeliverDay(apiSpuVO.getMaxDeliverDay());
                response.setImg(apiSpuVO.getImg());
                response.setVideo(apiSpuVO.getVideo());
                response.setScrollImg(apiSpuVO.getScrollImg());
                response.setDealNum(apiSpuVO.getDealNum());

                //查询sku详情
                List<ApiSkuVO> apiSkuVOS = goodsApi.skuList(response.getSpuId());
                //填充sku详情
                response.setSkuDetailList(TransferUtils.transfers(apiSkuVOS, DistributionGoodsDetailRes.SkuDetail::new));

                //查询门店自己设置的零售价
                List<StoreGoodsDTO> distributionSkuList = getDistributionDetailList(channelId, goodsId, false);
                if (CollectionUtil.isNotEmpty(distributionSkuList)) {
                    Map<Long, StoreGoodsDTO> map = distributionSkuList.stream().collect(CommonUtil.toMap(StoreGoodsDTO::getSkuId));
                    for (DistributionGoodsDetailRes.SkuDetail skuDetail : response.getSkuDetailList()) {
                        StoreGoodsDTO storeDistributionEntity = map.get(skuDetail.getId());
                        if (storeDistributionEntity != null) {
                            // 平台采购价覆盖供货价
                            skuDetail.setSupplyPrice(skuDetail.getSalePrice());
                            // 填充零售价
                            skuDetail.setSalePrice(storeDistributionEntity.getSellPrice());
                            skuDetail.setDistributionId(storeDistributionEntity.getId());
                        }
                    }
                }
            }
        }

        return response;
    }

    @Override
    public List<Long> filterNotDistributedGoodsIds(Long channelId, List<Long> goodsIdList) {
        if (channelId == null || CollUtil.isEmpty(goodsIdList)) {
            return Collections.emptyList();
        }
        List<Long> existIds = storeGoodsRepository.queryChannelExistSpuIdList(channelId, goodsIdList);
        return goodsIdList.stream()
                .filter(Objects::nonNull)
                .distinct()
                .filter(id -> !existIds.contains(id))
                .collect(Collectors.toList());
    }

    @Override
    public List<Long> queryChannelExistGoodsIds(Long channelId, List<Long> goodsIdList) {
        return storeGoodsRepository.queryChannelExistSpuIdList(channelId, goodsIdList);
    }

    @Override
    public Long queryGoodsIdById(Long id, Long channelId) {
        return storeGoodsRepository.queryGoodsIdById(id, channelId);
    }

    /**
     * 取消选品
     *
     * <p>该渠道商该商品全部铺货行任一处于上架态或真实销量 sell_num>0 即拒绝,
     * 虚拟销量不参与判定; 错误文案统一, 不暴露具体销量</p>
     *
     * @param goodsId   商品ID
     * @param channelId 渠道商账号ID
     */
    @Override
    public void cancelSelected(Long goodsId, Long channelId) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setSpuId(goodsId);
        query.setChannelId(channelId);
        boolean blocked = storeGoodsRepository.queryDistributionsList(query).stream()
                .anyMatch(row -> StoreGoodsEnum.State.LISTED == row.getState()
                        || (row.getSellNum() != null && row.getSellNum() > 0));
        ThrowsException.isTrue(blocked, StoreErrorCode.GOODS_LISTED_OR_HAS_SALES);
        storeGoodsRepository.cancelSelected(goodsId, channelId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int syncModelShopGoods(Long modelShopChannelId, Long channelId, List<Long> spuIdList) {
        if (modelShopChannelId == null || channelId == null || CollUtil.isEmpty(spuIdList)) {
            return 0;
        }
        List<Long> spuIds = spuIdList.stream().filter(Objects::nonNull).distinct().toList();
        // 目标渠道已有选品的商品不覆盖, 保留其售价与销量
        List<Long> waitCopy = filterNotDistributedGoodsIds(channelId, spuIds);
        if (CollUtil.isEmpty(waitCopy)) {
            return 0;
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.resetQueryList();
        query.setChannelId(modelShopChannelId);
        query.setStoreId(modelShopChannelId);
        query.setSpuIdList(waitCopy);
        List<StoreGoodsDTO> sourceGoods = storeGoodsRepository.queryDistributionsList(query);
        if (CollUtil.isEmpty(sourceGoods)) {
            log.warn("样板店商品复制跳过: 源渠道无对应铺货, modelShopChannelId={}, spuIds={}",
                    modelShopChannelId, waitCopy);
            return 0;
        }
        List<StoreGoodsDTO> sourceSpuList = sourceGoods.stream()
                .filter(item -> item.getDataType() == StoreGoodsEnum.Type.SPU)
                .toList();
        List<StoreGoodsDTO> sourceSkuList = sourceGoods.stream()
                .filter(item -> item.getDataType() == StoreGoodsEnum.Type.SKU)
                .toList();
        if (CollUtil.isEmpty(sourceSpuList)) {
            return 0;
        }

        Map<Long, Long> sourceSpuSelectionIdToTargetId = new HashMap<>();
        int copiedCount = 0;
        for (StoreGoodsDTO sourceSpu : sourceSpuList) {
            StoreGoodsDTO targetSpu = buildModelShopCopy(sourceSpu, channelId, sourceSpu.getGoodsId());
            targetSpu.setDataType(StoreGoodsEnum.Type.SPU);
            targetSpu = storeGoodsRepository.save(targetSpu);
            ThrowsException.isTrue(targetSpu.getId() == null, BaseErrorCode.PARAM, "复制SPU选品未返回ID");
            sourceSpuSelectionIdToTargetId.put(sourceSpu.getId(), targetSpu.getId());
            if (sourceSpu.getGoodsId() != null) {
                sourceSpuSelectionIdToTargetId.putIfAbsent(sourceSpu.getGoodsId(), targetSpu.getId());
            }
            if (sourceSpu.getSpuId() != null) {
                sourceSpuSelectionIdToTargetId.putIfAbsent(sourceSpu.getSpuId(), targetSpu.getId());
            }
            copiedCount++;
        }

        List<StoreGoodsDTO> targetSkuList = new ArrayList<>();
        for (StoreGoodsDTO sourceSku : sourceSkuList) {
            Long targetSpuSelectionId = sourceSpuSelectionIdToTargetId.get(sourceSku.getGoodsId());
            if (targetSpuSelectionId == null) {
                targetSpuSelectionId = sourceSpuSelectionIdToTargetId.get(sourceSku.getSpuId());
            }
            if (targetSpuSelectionId == null) {
                log.warn("样板店 SKU 选品缺少对应 SPU 选品: skuId={}, goodsId={}, spuId={}",
                        sourceSku.getSkuId(), sourceSku.getGoodsId(), sourceSku.getSpuId());
                continue;
            }
            StoreGoodsDTO targetSku = buildModelShopCopy(sourceSku, channelId, targetSpuSelectionId);
            targetSku.setDataType(StoreGoodsEnum.Type.SKU);
            targetSkuList.add(targetSku);
        }
        if (CollUtil.isNotEmpty(targetSkuList)) {
            storeGoodsRepository.batchSave(targetSkuList);
            copiedCount += targetSkuList.size();
        }
        return copiedCount;
    }

    /**
     * 重建样板店选品，只保留目标渠道可继续使用的商品业务字段。
     *
     * @param source 样板店选品
     * @param channelId 目标渠道商账号ID
     * @param goodsId 目标选品关联ID，SPU行保留基础SPU ID，SKU行指向新SPU选品ID
     * @return 待保存的全新选品记录
     */
    private StoreGoodsDTO buildModelShopCopy(StoreGoodsDTO source, Long channelId, Long goodsId) {
        StoreGoodsDTO target = new StoreGoodsDTO();
        target.setGoodsId(goodsId);
        target.setSpuId(source.getSpuId());
        target.setSpuCode(source.getSpuCode());
        target.setSkuId(source.getSkuId());
        target.setMarketId(source.getMarketId());
        target.setSource(source.getSource());
        target.setDataType(source.getDataType());
        target.setSellPrice(source.getSellPrice());
        target.setUnitPrice(source.getUnitPrice());
        target.setSupplierPrice(source.getSupplierPrice());
        target.setGoodsInfo(TransferUtils.transfer(source.getGoodsInfo(), StoreGoodsInfo::new));
        target.setName(source.getName());
        target.setSpuCategoryId(source.getSpuCategoryId());
        target.setStoreId(channelId);
        target.setChannelId(channelId);
        target.setState(StoreGoodsEnum.State.UNLISTED);
        target.setSubState(StoreGoodsEnum.SubState.PENDING_LISTING);
        target.setSellNum(0);
        target.setVirtualSaleNum(RandomUtil.randomInt(0, 1001));
        target.setUpTime(null);
        return target;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindVideo(Long channelId, Long storeGoodsId, Long materialId, Long videoCategoryId) {
        // 查询门店商品
        StoreGoodsQuery goodsQuery = new StoreGoodsQuery();
        goodsQuery.setId(storeGoodsId);
        StoreGoodsDTO storeGoods = storeGoodsRepository.detail(goodsQuery);
        ThrowsException.isTrue(storeGoods == null, BaseErrorCode.NODATA);
        ThrowsException.isTrue(!storeGoods.getChannelId().equals(channelId), BaseErrorCode.NO_AUTH, "无权操作此商品");

        Long spuId = storeGoods.getSpuId();
        ApiSpuVO spu = goodsApi.spu(spuId);
        ThrowsException.isTrue(spu == null || spu.getAccountId() == null, BaseErrorCode.NODATA, "商品供应商");

        // 如果已有关联视频，先下架
        if (storeGoods.getVideoId() != null) {
            contentApi.offlineGoodsVideo(storeGoods.getVideoId());
            log.info("下架旧营销视频: storeGoodsId={}, oldVideoId={}", storeGoodsId, storeGoods.getVideoId());
        }

        Long newVideoId = contentApi.createGoodsVideo(channelId, materialId, storeGoodsId, spuId,
                spu.getAccountId(), videoCategoryId);

        // 更新门店商品的 videoId
        StoreGoodsDTO updateDTO = new StoreGoodsDTO();
        updateDTO.setId(storeGoodsId);
        updateDTO.setVideoId(newVideoId);
        StoreGoodsInfo storeGoodsInfo = new StoreGoodsInfo();
        storeGoodsInfo.setMaterialId(materialId);
        updateDTO.setGoodsInfo(storeGoodsInfo);
        // 更新 goodsInfo 中的 materialId
        storeGoodsRepository.update(updateDTO, null);

        log.info("门店商品关联营销视频成功: storeGoodsId={}, videoId={}, materialId={}",
                storeGoodsId, newVideoId, materialId);
    }

}
