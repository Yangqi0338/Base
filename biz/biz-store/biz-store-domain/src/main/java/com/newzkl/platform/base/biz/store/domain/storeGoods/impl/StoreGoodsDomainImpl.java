package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.MarketApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.model.dto.StateNotifyDTO;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.DistributionRandomPageQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.req.DistributionsUpdateReq;
import com.newzkl.platform.base.biz.store.model.req.StoreGoodsUpdateAggReq;
import com.newzkl.platform.base.biz.store.model.req.GoodsStateAlterReq;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.*;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.CommonUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.constant.MarketErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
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
    /** 商品销量提供方(反向扩展点): 未装配时跳过销量回填 */
    private final ObjectProvider<GoodsSalesProvider> goodsSalesProvider;

    @Override
    public void upDownEvent(SpuEnum.State enable, List<Long> spuIdList) {
        StoreGoodsEnum.State state = enable == SpuEnum.State.PLATFORM_DOWN ?
                StoreGoodsEnum.State.PLATFORM_UNLISTED : StoreGoodsEnum.State.LISTED;
        StoreGoodsDTO storeGoodsDTO = new StoreGoodsDTO();
        storeGoodsDTO.setState(state);

        StoreGoodsQuery storeGoodsQuery = new StoreGoodsQuery();
        storeGoodsQuery.setStateNot(state);
        storeGoodsQuery.setGoodsIds(spuIdList);
        int effectRows = storeGoodsRepository.update(storeGoodsDTO, storeGoodsQuery);
    }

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
        if (spuRow == null || StoreGoodsEnum.State.PLATFORM_UNLISTED == spuRow.getState()) {
            throw invalidDistributionException();
        }

        // 请求字段名(goodsState)与铺货行字段名(state)不同, 必须显式映射, 不能依赖同名 Bean 拷贝
        StoreGoodsEnum.State goodsState = resolveGoodsState(updateReqs, spuRow.getId());
        List<StoreGoodsDTO> distributions = new ArrayList<>(updateReqs.size());
        for (DistributionsUpdateReq updateReq : updateReqs) {
            StoreGoodsDTO distribution = TransferUtils.transfer(updateReq, StoreGoodsDTO::new);
            distribution.setState(updateReq.getGoodsState() != null ? updateReq.getGoodsState() : goodsState);
            distributions.add(distribution);
        }

        StateNotifyDTO stateNotifyDTO = new StateNotifyDTO();
        stateNotifyDTO.setChannelId(req.getChannelId());
        stateNotifyDTO.setDistributionId(spuRow.getId());
        stateNotifyDTO.setGoodsId(spuRow.getSpuId());
        stateNotifyDTO.setGoodsState(goodsState);

        // 上架: 父行售价取本次提交内最小售价并刷新上架时间, 其它状态沿用原逻辑只回状态不落库
        if (StoreGoodsEnum.State.LISTED == goodsState) {
            Money minSellPrice = distributions.stream()
                    .map(StoreGoodsDTO::getSellPrice)
                    .filter(Objects::nonNull)
                    .min(Comparator.comparingLong(Money::getCent))
                    .orElse(Money.nullVal());
            if (Money.isNull(minSellPrice) || !minSellPrice.greaterThanZero()) {
                throw new PlatformException(BaseErrorCode.PARAM, "销售价为空或小于0");
            }
            // 父行请求项必然存在: 父行主键已在回查集合内, 且请求行与主键一一对应
            StoreGoodsDTO spuDistribution = CollUtil.findOne(distributions,
                    it -> Objects.equals(spuRow.getId(), it.getId()));
            spuDistribution.setSellPrice(minSellPrice);
            spuDistribution.setUpTime(LocalDateTime.now());
            storeGoodsRepository.batchUpdateStoreGoods(distributions);
        }
        return stateNotifyDTO;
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
    private static PlatformException invalidDistributionException() {
        return new PlatformException(BaseErrorCode.PARAM, "选品无效或错误的状态");
    }

    @Override
    public Page<StoreGoodsRes> queryDistributions(StoreGoodsQuery query) {
        query.setDataType(StoreGoodsEnum.Type.SPU);
        Page<StoreGoodsDTO> page = storeGoodsRepository.page(query);

        // StoreName和skuIds
        Page<StoreGoodsRes> resPage = TransferUtils.transferPage(page, StoreGoodsRes.class);
        // 回填渠道商名称 (channelId 由 DTO 同名拷贝, 批量一次 RPC)
        List<Long> channelIdList = resPage.getRecords().stream()
                .map(StoreGoodsRes::getChannelId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, String> channelNameMap = channelApi.channelNameMap(channelIdList);
        resPage.getRecords().forEach(res -> res.setChannelName(channelNameMap.get(res.getChannelId())));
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
        });
        return resPage;
    }

    @Override
    public void goodsDistribution(Long channelId, Long goodsId) {
        // 查询商品信息，若不是自营商品，必须有选品数据支持,若查不到市场id则判定为未选品
        List<DistributionGoodsInfoVO> distributionGoodsInfos = marketApi.queryGoodsDistribution(channelId, goodsId);
        if (CollUtil.isEmpty(distributionGoodsInfos)) {
            throw new PlatformException(MarketErrorCode.NOT_EXIST_OR_STATE_ERROR);
        }

        List<StoreGoodsDTO> storeGoodsList = new ArrayList<>();
        distributionGoodsInfos.forEach(x -> {
            storeGoodsList.add(buildStoreGoods(x, channelId, goodsId));
        });
        // 过滤已铺货数据, 避免重复保存
        List<StoreGoodsDTO> newStoreGoodsList = filterDuplicated(storeGoodsList, channelId, goodsId);
        if (CollUtil.isNotEmpty(newStoreGoodsList)) {
            // 批量保存铺货数据
            storeGoodsRepository.batchSave(newStoreGoodsList);
        }
    }

    /**
     * 过滤已铺货的数据
     *
     * <p>查询该渠道下该商品的全部铺货记录, 按 goodsId+skuId+dataType+storeId 组合键比对,
     * 剔除已存在的待保存数据, 只返回从未铺货过的数据</p>
     *
     * @param storeGoodsList 待保存的铺货数据
     * @param channelId      渠道商账号ID, 同时作为铺货数据的 storeId
     * @param goodsId        商品ID
     * @return 未铺货过的数据, 可能为空列表
     */
    private List<StoreGoodsDTO> filterDuplicated(List<StoreGoodsDTO> storeGoodsList, Long channelId, Long goodsId) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setGoodsId(goodsId);
        query.setChannelId(channelId);
        query.setStoreId(channelId);
        List<StoreGoodsDTO> existList = storeGoodsRepository.queryDistributionsList(query);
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

    /**
     * 铺货数据唯一键
     *
     * @param storeGoods 铺货数据
     * @return goodsId+skuId+dataType+storeId 拼接的判重键
     */
    private static String distributionKey(StoreGoodsDTO storeGoods) {
        return storeGoods.getGoodsId() + ":" + storeGoods.getSkuId() + ":" + storeGoods.getDataType() + ":" + storeGoods.getStoreId();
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

    @Override
    public void alterGoodsState(GoodsStateAlterReq req) {
        // 仅更新上下架状态: goods_id + channel_id(必) + store_id(可选, 空则全部门店) 条件更新
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setGoodsId(req.getGoodsId());
        query.setChannelId(req.getChannelId());
        query.setStoreId(req.getStoreId());
        // 更新前校验商品存在, 查不到提示前端
        StoreGoodsDTO exist = storeGoodsRepository.queryOneDistributions(query);
        if (exist == null) {
            throw new PlatformException(BaseErrorCode.NODATA, "商品不存在");
        }
        StoreGoodsEnum.State goodsState = StoreGoodsEnum.State.getState(req.getState());
        if (goodsState == null) {
            // 非法状态码不产生任何更新, 避免空 SET 子句的非法 SQL
            return;
        }
        StoreGoodsDTO dto = new StoreGoodsDTO();
        dto.setState(goodsState);
        storeGoodsRepository.update(dto, query);
    }

    private StoreGoodsDTO buildStoreGoods(DistributionGoodsInfoVO distributionGoodsInfoVO, Long channelId, Long goodsId) {
        StoreGoodsDTO storeGoods = TransferUtils.transfer(distributionGoodsInfoVO, StoreGoodsDTO::new);
        // goodsId 新语义: dataType=1(SKU)时=选品 SPU id, dataType=0 时与 spuId 同值 (spu.id 由雪花生成)
        storeGoods.setGoodsId(goodsId);
        // spuId = 原 goodsId 语义 (spu.id)
        storeGoods.setSpuId(goodsId);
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
        storeGoods.setDataType(distributionGoodsInfoVO.getSkuId() == 0 ? StoreGoodsEnum.Type.SPU : StoreGoodsEnum.Type.SKU);
        storeGoods.setStoreId(channelId);
        storeGoods.setChannelId(channelId);
        storeGoods.setState(StoreGoodsEnum.State.PENDING_LISTING);
        storeGoods.setSupplierPrice(distributionGoodsInfoVO.getSellPrice());
        storeGoods.setUpTime(LocalDateTime.now());
        return storeGoods;
    }

    @Override
    public void delGoods(Long goodsId) {
        storeGoodsRepository.delGoods(goodsId, SecurityUtils.getAccountId());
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
        if (!deletableCount.equals((long) uniqueGoodsIdList.size())) {
            throw new PlatformException(BaseErrorCode.CUSTOM,
                    "部分商品不存在或不符合删除条件(待上架或下架且销量为0)");
        }
        uniqueGoodsIdList.forEach(goodsId -> {
            storeGoodsRepository.delGoods(goodsId, accountId);
        });
    }

    @Override
    public Page<DistributionRandomVO> randomSelectedGoodsPage(DistributionRandomPageQuery query) {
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
            if (randomVo.getVirtualSaleNum() == null) {
                randomVo.setVirtualSaleNum(0);
            }
            StoreGoodsInfo goodsInfo = dto.getGoodsInfo();
            if (goodsInfo != null) {
                randomVo.setImg(goodsInfo.getSpuImg());
            }
            randomVo.setStoreName(storeNameMap.get(randomVo.getStoreId()));
        });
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

    @Override
    public void platformStoreListed(Long id) {
        storeGoodsRepository.platformStoreListed(id);
    }

    @Override
    public void platformStoreUnlisted(Long id) {
        storeGoodsRepository.platformStoreUnlisted(id);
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
     * <p>sellNum/virtualSaleNum null→0 (C 端列表语义, 铺货行 sell_num 可空);
     * storeName 按 storeId 批量映射(旧版推荐接口未返, 前端集市页渲染需要, 本次补齐)。</p>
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
            if (item.getVirtualSaleNum() == null) {
                item.setVirtualSaleNum(0);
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
    public StoreGoodsDTO queryDistributionsByCondition(StoreGoodsQuery query) {
        return storeGoodsRepository.queryOneDistributions(query);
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
            //查询spu详情
            ApiSpuVO apiSpuVO = goodsApi.spu(goodsId);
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
                response.setFreightTemplateName(apiSpuVO.getFreightTemplateName());
                response.setDeliverTimeType(apiSpuVO.getDeliverTimeType());
                response.setMaxDeliverDay(apiSpuVO.getMaxDeliverDay());
                response.setImg(apiSpuVO.getImg());
                response.setVideo(apiSpuVO.getVideo());
                response.setSkuId(apiSpuVO.getId());
                response.setScrollImg(apiSpuVO.getScrollImg());
                response.setDealNum(apiSpuVO.getDealNum());
                response.setSellNum(apiSpuVO.getSellNum());

                //查询sku详情
                List<ApiSkuVO> apiSkuVOS = goodsApi.skuList(goodsId);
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
        List<Long> existIds = storeGoodsRepository.queryChannelExistGoodsIds(channelId, goodsIdList);
        return goodsIdList.stream()
                .filter(Objects::nonNull)
                .distinct()
                .filter(id -> !existIds.contains(id))
                .collect(Collectors.toList());
    }

    @Override
    public List<Long> queryChannelExistGoodsIds(Long channelId, List<Long> goodsIdList) {
        return storeGoodsRepository.queryChannelExistGoodsIds(channelId, goodsIdList);
    }

    @Override
    public Long queryGoodsIdById(Long id, Long channelId) {
        return storeGoodsRepository.queryGoodsIdById(id, channelId);
    }

    @Override
    public void cancelSelected(Long goodsId, Long channelId) {
        storeGoodsRepository.cancelSelected(goodsId, channelId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int syncModelShopGoods(Long modelShopChannelId, Long channelId, List<Long> goodsIdList) {
        if (modelShopChannelId == null || channelId == null || CollUtil.isEmpty(goodsIdList)) {
            return 0;
        }
        List<Long> spuIds = goodsIdList.stream().filter(Objects::nonNull).distinct().toList();
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.resetQueryList();
        query.setChannelId(modelShopChannelId);
        query.setStoreId(modelShopChannelId);
        query.setGoodsIds(spuIds);
        query.setDataType(StoreGoodsEnum.Type.SPU);
        List<StoreGoodsDTO> sourceList = storeGoodsRepository.queryDistributionsList(query);
        if (CollUtil.isEmpty(sourceList)) {
            return 0;
        }

        List<StoreGoodsDTO> sourceSpuList = new ArrayList<>();
        List<StoreGoodsDTO> sourceSkuList = new ArrayList<>();
        for (Long spuId : spuIds) {
            StoreGoodsQuery sourceQuery = new StoreGoodsQuery();
            sourceQuery.setChannelId(modelShopChannelId);
            sourceQuery.setStoreId(modelShopChannelId);
            sourceQuery.setSpuId(spuId);
            sourceQuery.resetQueryList();
            List<StoreGoodsDTO> sourceGoods = storeGoodsRepository.queryDistributionsList(sourceQuery);
            sourceSpuList.addAll(sourceGoods.stream()
                    .filter(item -> item.getDataType() == StoreGoodsEnum.Type.SPU)
                    .toList());
            sourceSkuList.addAll(sourceGoods.stream()
                    .filter(item -> item.getDataType() == StoreGoodsEnum.Type.SKU)
                    .toList());
        }
        if (CollUtil.isEmpty(sourceSpuList)) {
            return 0;
        }

        // 新复制链路按 spuId 清理目标侧整组记录，兼容 SKU goodsId 指向旧 SPU 选品 ID 的数据。
        for (Long spuId : spuIds) {
            StoreGoodsQuery targetQuery = new StoreGoodsQuery();
            targetQuery.setChannelId(channelId);
            targetQuery.setStoreId(channelId);
            targetQuery.setSpuId(spuId);
            targetQuery.resetQueryList();
            storeGoodsRepository.queryDistributionsList(targetQuery).stream()
                    .map(StoreGoodsDTO::getGoodsId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .forEach(goodsId -> storeGoodsRepository.cancelSelected(goodsId, channelId));
        }

        Map<Long, Long> sourceSpuSelectionIdToTargetId = new HashMap<>();
        int copiedCount = 0;
        for (StoreGoodsDTO sourceSpu : sourceSpuList) {
            StoreGoodsDTO targetSpu = buildModelShopCopy(sourceSpu, channelId, sourceSpu.getGoodsId());
            targetSpu.setDataType(StoreGoodsEnum.Type.SPU);
            targetSpu = storeGoodsRepository.save(targetSpu);
            if (targetSpu.getId() == null) {
                throw new PlatformException(BaseErrorCode.PARAM, "复制SPU选品未返回ID");
            }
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
        target.setState(StoreGoodsEnum.State.PENDING_LISTING);
        target.setSellNum(0);
        target.setVirtualSaleNum(RandomUtil.randomInt(0, 1001));
        target.setUpTime(null);
        return target;
    }

}
