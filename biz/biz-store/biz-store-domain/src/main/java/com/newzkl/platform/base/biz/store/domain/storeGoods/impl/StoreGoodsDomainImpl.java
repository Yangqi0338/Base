package com.newzkl.platform.base.biz.store.domain.storeGoods.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.model.dto.distribution.ChannelGoodsRecordDTO;
import com.newzkl.platform.base.biz.store.model.dto.distribution.StateNotifyDTO;
import com.newzkl.platform.base.biz.store.model.dto.distribution.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.distribution.DistributionRandomPageQuery;
import com.newzkl.platform.base.biz.store.model.query.distribution.DistributionsPageQuery;
import com.newzkl.platform.base.biz.store.model.query.distribution.DistributionsQuery;
import com.newzkl.platform.base.biz.store.model.query.distribution.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.req.distribution.DistributionsBatchUpdateReq;
import com.newzkl.platform.base.biz.store.model.req.distribution.GoodsStateAlterReq;
import com.newzkl.platform.base.biz.store.model.res.distribution.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.res.distribution.DistributionGoodsListRes;
import com.newzkl.platform.base.biz.store.model.rpc.distribution.DistributionRandomRPCVO;
import com.newzkl.platform.base.biz.store.model.vo.distribution.*;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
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
    /** 商品销量提供方(反向扩展点): 未装配时跳过销量回填 */
    private final ObjectProvider<GoodsSalesProvider> goodsSalesProvider;

    @Override
    public void upDownEvent(SpuEnum.State enable, List<Long> spuIdList) {
        StoreGoodsEnum.State state = enable == SpuEnum.State.PLATFORM_DOWN ?
                StoreGoodsEnum.State.PLATFORM_UNLISTED : StoreGoodsEnum.State.LISTED;
        StoreGoodsDTO storeGoodsDTO = new StoreGoodsDTO();
        storeGoodsDTO.setGoodsState(state);

        StoreGoodsQuery storeGoodsQuery = new StoreGoodsQuery();
        storeGoodsQuery.setStateNot(state);
        storeGoodsQuery.setGoodsIds(spuIdList);
        int effectRows = storeGoodsRepository.update(storeGoodsDTO, storeGoodsQuery);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StateNotifyDTO batchUpdateDistributions(DistributionsBatchUpdateReq req) {
        List<StoreGoodsDTO> distributions = TransferUtils.transfers(req.getUpdateReqs(), StoreGoodsDTO::new, (source, target) -> {
            target.setNeedUpdate(CommonEnum.YesOrNo.NO.getCode());
        });
        if (CollUtil.isNotEmpty(distributions)) {
            StoreGoodsDTO newSpuDistribution = CollUtil.getFirst(distributions);
            StoreGoodsDTO spuDistribution = CollUtil.getFirst(
                    storeGoodsRepository.getByIds(List.of(CollUtil.getFirst(distributions).getId()))
            );
            if (spuDistribution == null || spuDistribution.getGoodsState() == StoreGoodsEnum.State.PLATFORM_UNLISTED) {
                    throw new PlatformException(BaseErrorCode.PARAM, "选品无效或错误的状态");
            }
            TransferUtils.transfer(newSpuDistribution, spuDistribution);

            StoreGoodsEnum.State goodsState = spuDistribution.getGoodsState();
            if (StoreGoodsEnum.State.LISTED == goodsState) {
                // 售价 (Money 分); spu 售价为空或非正时, 取子项中最大售价兜底
                Money sellPrice = spuDistribution.getSellPrice();
                if (sellPrice == null || !sellPrice.greaterThanZero()) {
                    Money maxSellPrice = distributions.stream()
                            .map(StoreGoodsDTO::getSellPrice)
                            .filter(Objects::nonNull)
                            .max(Comparator.comparingLong(Money::getCent))
                            .orElse(null);
                    if (maxSellPrice == null || !maxSellPrice.greaterThanZero()) {
                        throw new PlatformException(BaseErrorCode.PARAM, "销售价为空或小于0");
                    } else {
                        spuDistribution.setSellPrice(maxSellPrice);
                    }
                }
                spuDistribution.setUpTime(LocalDateTime.now());
                storeGoodsRepository.batchUpdateDistributions(distributions);
            }

            StateNotifyDTO stateNotifyDTO = new StateNotifyDTO();
            stateNotifyDTO.setChannelId(req.getChannelId());
            stateNotifyDTO.setDistributionId(spuDistribution.getId());
            stateNotifyDTO.setGoodsId(spuDistribution.getSpuId());
            stateNotifyDTO.setGoodsState(goodsState);
            return stateNotifyDTO;
        }
        return null;
    }

    @Override
    public Page<DistributionGoodsListRes> queryDistributionsChannel(DistributionsQuery req) {
        Page<DistributionGoodsListRes> page = storeGoodsRepository.queryDistributionsChannel(req);
        fillSellNum(req.getChannelId(), page.getRecords());
        return page;
    }

    /**
     * 回填铺货商品销量
     *
     * <p>销量事实由外部能力模块(销量提供方)承载, 本域按"渠道商 + 本页商品"一次批量取数后覆盖库内冗余值:
     * 未装配实现、渠道商账号缺失或取数异常时均保持原值(不伪装成 0), 只有确实无成交才落 0</p>
     *
     * @param channelId 渠道商账号
     * @param records   当前页铺货商品
     */
    private void fillSellNum(Long channelId, List<DistributionGoodsListRes> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        if (channelId == null) {
            log.warn("[market][distribution] 铺货列表缺少渠道商账号, 跳过销量回填");
            return;
        }
        GoodsSalesProvider provider = goodsSalesProvider.getIfAvailable();
        if (provider == null) {
            log.warn("[market][distribution] 商品销量提供方未装配, 跳过铺货商品销量回填");
            return;
        }
        List<Long> spuIds = records.stream()
                .map(DistributionGoodsListRes::getGoodsId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(java.util.stream.Collectors.toList());
        if (CollUtil.isEmpty(spuIds)) {
            return;
        }
        Map<Long, Integer> sellNumMap;
        try {
            sellNumMap = provider.queryChannelGoodsSales(channelId, spuIds);
        } catch (Exception e) {
            log.error("[market][distribution] 铺货商品销量取数失败, 保持原值: channelId={}, spuCount={}",
                    channelId, spuIds.size(), e);
            return;
        }
        if (sellNumMap == null) {
            return;
        }
        records.forEach(record -> {
            if (record.getGoodsId() != null) {
                record.setSellNum(sellNumMap.getOrDefault(record.getGoodsId(), 0));
            }
        });
    }

    @Override
    public Page<DistributionGoodsListOPVO> queryDistributionsOverallPlatform(DistributionsPageQuery query) {
        Page<DistributionGoodsListOPVO> page = TransferUtils.transferPage(storeGoodsRepository.queryDistributionsOverallPlatform(query), DistributionGoodsListOPVO::new);
        List<DistributionGoodsListOPVO> list = page.getRecords();
        if (CollUtil.isEmpty(list)) {
            return page;
        }
        list.forEach(item -> {
            if (item.getSellNum() == null) {
                item.setSellNum(0);
            }
            if (item.getVirtualSaleNum() == null) {
                item.setVirtualSaleNum(0);
            }
        });
        // 门店名富化(对等旧 storeFacade.batchQueryStoreInfo), storeId 为 String 需安全转 Long
        List<Long> storeIds = list.stream()
                .map(DistributionGoodsListOPVO::getStoreId)
                .filter(StrUtil::isNotBlank)
                .map(StoreGoodsDomainImpl::parseLongOrNull)
                .filter(Objects::nonNull)
                .distinct()
                .collect(java.util.stream.Collectors.toList());
        Map<Long, String> storeNameMap = storeGoodsRepository.mapStoreNames(storeIds);
        list.forEach(item -> {
            Long storeId = parseLongOrNull(item.getStoreId());
            if (storeId != null) {
                item.setStoreName(storeNameMap.get(storeId));
            }
        });
        return page;
    }

    @Override
    public List<Long> getSpuIdsBySkuId(Long skuId) {
        return storeGoodsRepository.getSpuIdsBySkuId(skuId);
    }

    @Override
    public void goodsDistribution(Long channelId, Long goodsId) {
        // 查询商品信息，若不是自营商品，必须有选品数据支持,若查不到市场id则判定为未选品
        DistributionGoodsInfoVO distributionGoodsInfoVO = storeGoodsRepository.queryGoodsDistribution(goodsId, channelId);
        if (distributionGoodsInfoVO == null) {
            throw new PlatformException(MarketErrorCode.NOT_EXIST_OR_STATE_ERROR);
        }

        List<StoreGoodsDTO> storeGoodsList = new ArrayList<>();
        storeGoodsList.add(buildStoreGoods(distributionGoodsInfoVO, channelId, goodsId));
        // 查询商品对应的sku信息
        List<DistributionGoodsInfoVO> distributionGoodsInfos = storeGoodsRepository.queryGoodsDistributionSku(goodsId);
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
        dto.setGoodsState(goodsState);
        storeGoodsRepository.update(dto, query);
    }

    @Override
    public List<ChannelGoodsRecordDTO> listListedRecords(List<Long> spuIds, Integer limit) {
        return storeGoodsRepository.queryListedRecords(spuIds, limit);
    }

    private StoreGoodsDTO buildStoreGoods(DistributionGoodsInfoVO distributionGoodsInfoVO, Long channelId, Long goodsId) {
        StoreGoodsDTO storeGoods = TransferUtils.transfer(distributionGoodsInfoVO, StoreGoodsDTO::new);
        // goodsId 新语义: dataType=1(SKU)时=选品 SPU id, dataType=0 时与 spuId 同值 (spu.id 由雪花生成)
        storeGoods.setGoodsId(goodsId);
        // spuId = 原 goodsId 语义 (spu.id)
        storeGoods.setSpuId(goodsId);
        // goodsInfo
        StoreGoodsInfoVO goodsInfo = new StoreGoodsInfoVO();
        goodsInfo.setName(distributionGoodsInfoVO.getName());
        goodsInfo.setImg(distributionGoodsInfoVO.getImg());
        storeGoods.setGoodsInfo(goodsInfo);
        storeGoods.setVirtualSaleNum(RandomUtil.randomInt(0, 1001));
        storeGoods.setMarketId(distributionGoodsInfoVO.getMarketId());
        storeGoods.setDataType(distributionGoodsInfoVO.getSkuId() == 0 ? StoreGoodsEnum.Type.SPU : StoreGoodsEnum.Type.SKU);
        storeGoods.setStoreId(channelId);
        storeGoods.setChannelId(channelId);
        storeGoods.setGoodsState(StoreGoodsEnum.State.PENDING_LISTING);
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
        Page<DistributionRandomVO> page = storeGoodsRepository.randomSelectedGoodsPage(query);
        List<DistributionRandomVO> list = page.getRecords();
        if (CollUtil.isEmpty(list)) {
            return page;
        }
        list.forEach(item -> {
            if (item.getSellNum() == null) {
                item.setSellNum(0);
            }
            if (item.getVirtualSaleNum() == null) {
                item.setVirtualSaleNum(0);
            }
        });
        // 门店名富化(对等旧 storeFacade.batchQueryStoreInfo)
        List<Long> storeIds = list.stream()
                .map(DistributionRandomVO::getStoreId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(java.util.stream.Collectors.toList());
        Map<Long, String> storeNameMap = storeGoodsRepository.mapStoreNames(storeIds);
        list.forEach(item -> item.setStoreName(storeNameMap.get(item.getStoreId())));
        return page;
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
    public Map<Long, List<DistributionRandomRPCVO>> queryRandomDistributionByStoreIdList(List<Long> storeIdList, Integer limitNum) {
        return storeGoodsRepository.queryRandomDistributionByStoreIdList(storeIdList, limitNum);
    }

    @Override
    public StoreGoodsDTO queryDistributionsByCondition(StoreGoodsQuery query) {
        return storeGoodsRepository.queryOneDistributions(query);
    }

    @Override
    public List<StoreGoodsDTO> getByIds(List<Long> ids) {
        return storeGoodsRepository.getByIds(ids);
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
                response.setGoodsType(apiSpuVO.getGoodsType());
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
        target.setDataType(source.getDataType());
        target.setSellPrice(source.getSellPrice());
        target.setUnitPrice(source.getUnitPrice());
        target.setSupplierPrice(source.getSupplierPrice());
        target.setGoodsInfo(TransferUtils.transfer(source.getGoodsInfo(), StoreGoodsInfoVO::new));
        target.setStoreId(channelId);
        target.setChannelId(channelId);
        target.setGoodsState(StoreGoodsEnum.State.PENDING_LISTING);
        target.setSellNum(0);
        target.setVirtualSaleNum(RandomUtil.randomInt(0, 1001));
        target.setUpTime(null);
        return target;
    }

}
