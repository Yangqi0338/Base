package com.newzkl.platform.base.biz.store.application;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.*;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsInfo;
import com.newzkl.platform.base.biz.store.model.vo.StoreGoodsRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StoreGoodsProvider implements StoreGoodsFacade {

    private final StoreGoodsDomain storeGoodsDomain;
    private final StoreGoodsRepository storeGoodsRepository;
    private final GoodsApi goodsApi;

    @Override
    public void upDownEvent(UpDownReq req) {
        storeGoodsDomain.upDownEvent(req.getEnable(), req.getSpuIdList());
    }

    @Override
    public int refreshSnapshot(SpuIdRpcReq req) {
        return storeGoodsDomain.refreshSnapshot(req.getSpuId());
    }

    @Override
    public List<Long> getDistributedGoodsIdList(DistributedGoodsRpcQuery rpcQuery) {
        Long channelId = rpcQuery.getChannelId();
        List<StoreGoodsDTO> distributionDetailList = storeGoodsDomain.getDistributionDetailList(channelId, null, true);
        return CollUtil.map(distributionDetailList, StoreGoodsDTO::getGoodsId, true);
    }

    @Override
    public Map<Long, Integer> queryChannelSpuSellNum(ChannelGoodsRpcQuery query) {
        if (query == null) {
            return new HashMap<>();
        }
        Map<Long, Integer> sellNumMap = storeGoodsDomain.channelSpuSellNum(query.getChannelId(), query.getSpuIdList());
        return sellNumMap == null ? new HashMap<>() : sellNumMap;
    }

    @Override
    public Page<StoreGoodsDetailRpcVO> pageChannelSelectedSpu(ChannelSelectedSpuRpcQuery rpcQuery) {
        if (rpcQuery == null || rpcQuery.getChannelId() == null) {
            return new Page<>();
        }
        StoreGoodsQuery query = TransferUtils.transfer(rpcQuery, StoreGoodsQuery.class);
        query.setState(rpcQuery.getState());
        query.setCategoryId(rpcQuery.getCategoryId());
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setStoreId(rpcQuery.getChannelId());

        Page<StoreGoodsRes> page = storeGoodsDomain.queryDistributions(query);
        return TransferUtils.transferPage(page, StoreGoodsProvider::toChannelSelectedSpu);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void selectGoods(StoreGoodsSelectionRpcReq req) {
        if (req == null || req.getChannelId() == null || CollUtil.isEmpty(req.getSpuIdList())) {
            return;
        }
        for (Long spuId : req.getSpuIdList().stream().filter(Objects::nonNull).distinct().toList()) {
            storeGoodsDomain.goodsDistribution(req.getChannelId(), spuId);
        }
    }

    @Override
    public void createZeroProfitStoreGoods(StoreGoodsZeroProfitRpcReq req) {
        if (req == null || req.getChannelId() == null || req.getSpuId() == null) {
            return;
        }
        storeGoodsDomain.goodsDistributionZeroProfit(req.getChannelId(), req.getSpuId(),
                req.getPurchasePrice(), req.getSkuPurchasePrices());
    }

    @Override
    public List<Long> purchaseVoucherSpuIds(ChannelGoodsRpcQuery query) {
        return storeGoodsDomain.purchaseVoucherSpuIds(query.getChannelId(), query.getSpuIdList());
    }

    @Override
    public List<StoreGoodsDetailRpcVO> listSkuBySelectedSpuIds(StoreGoodsIdsRpcQuery rpcQuery) {
        if (rpcQuery == null || rpcQuery.getChannelId() == null || CollUtil.isEmpty(rpcQuery.getIdList())) {
            return List.of();
        }
        StoreGoodsQuery query = channelSkuQuery(rpcQuery.getChannelId());
        query.setGoodsIds(rpcQuery.getIdList());
        return TransferUtils.transfers(storeGoodsDomain.list(query), StoreGoodsDetailRpcVO.class);
    }

    @Override
    public List<StoreGoodsDetailRpcVO> listSelectedSkuByIds(StoreGoodsIdsRpcQuery rpcQuery) {
        if (rpcQuery == null || rpcQuery.getChannelId() == null || CollUtil.isEmpty(rpcQuery.getIdList())) {
            return List.of();
        }
        StoreGoodsQuery query = channelSkuQuery(rpcQuery.getChannelId());
        query.setIdList(rpcQuery.getIdList());
        return TransferUtils.transfers(storeGoodsDomain.list(query), StoreGoodsDetailRpcVO.class);
    }

    private StoreGoodsQuery channelSkuQuery(Long channelId) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setChannelId(channelId);
        query.setStoreId(channelId);
        query.setDataType(StoreGoodsEnum.Type.SKU);
        return query;
    }

    @Override
    public List<StoreGoodsDetailRpcVO> listByIdList(StoreGoodsIdsRpcQuery rpcQuery) {
        List<Long> idList = rpcQuery.getIdList();
        if (CollUtil.isEmpty(idList)) {
            return new ArrayList<>();
        }

        // 1. 查询铺货表数据
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setIdList(idList);
        List<StoreGoodsDTO> storeGoodsList = storeGoodsDomain.list(query);
        if (CollUtil.isEmpty(storeGoodsList)) {
            return new ArrayList<>();
        }

        // 2. 提取 SPU ID 列表，批量查询 SPU
        List<Long> spuIdList = storeGoodsList.stream()
                .map(StoreGoodsProvider::resolveSpuId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        List<ApiSpuVO> spuList = goodsApi.spuList(spuIdList);
        Map<Long, ApiSpuVO> spuMap = CollUtil.isEmpty(spuList) ? new HashMap<>() :
                spuList.stream().collect(Collectors.toMap(ApiSpuVO::getId, s -> s, (a, b) -> a));

        // 3. 提取 SKU ID 列表，批量查询 SKU
        List<ApiSkuVO> skuList = goodsApi.skuListBySpuIds(spuIdList);
        Map<Long, ApiSkuVO> skuMap = CollUtil.isEmpty(skuList) ? new HashMap<>() :
                skuList.stream().collect(Collectors.toMap(ApiSkuVO::getId, s -> s, (a, b) -> a));

        // 4. 组装结果
        List<StoreGoodsDetailRpcVO> result = new ArrayList<>();
        for (StoreGoodsDTO storeGoods : storeGoodsList) {
            StoreGoodsDetailRpcVO detail = TransferUtils.transfer(storeGoods, StoreGoodsDetailRpcVO.class);

            // 补足 SPU 信息
            ApiSpuVO spu = spuMap.get(resolveSpuId(storeGoods));
            if (spu != null) {
                detail.setFreightTemplateId(spu.getFreightTemplateId());
                detail.setSpuState(spu.getState());
                detail.setSpuImg(spu.getImg());
                detail.setSpuName(spu.getName());
                detail.setChannelType(spu.getChannelType());
                detail.setOutSpuId(spu.getOutSpuId());
                detail.setPlatformType(spu.getPlatformType());
                detail.setSupplierId(spu.getAccountId());
            }

            // 补足 SKU 信息
            ApiSkuVO sku = skuMap.get(storeGoods.getSkuId());
            if (sku != null) {
                detail.setSkuImg(sku.getImg());
                detail.setBarCode(sku.getBarCode());
                detail.setSkuName(sku.getName());
                detail.setWeight(sku.getWeight());
                detail.setVolume(sku.getVolume());
                detail.setSkuSupplyPrice(sku.getSupplyPrice());
                detail.setOutSkuId(sku.getOutSkuId());
                detail.setBuyStartQty(sku.getBuyStartQty());

                // 销售属性
                if (sku.getSaleAttribute() != null) {
                    String saleAttr = sku.getSaleAttribute().stream()
                            .map(attr -> attr.getName() + ":" + attr.getValue())
                            .collect(Collectors.joining(", "));
                    detail.setSaleAttribute(saleAttr);
                    detail.setSaleAttributeJson(JSONUtil.toJsonStr(sku.getSaleAttribute()));
                }
            }

            // 供货价口径(96-R3): 取 SKU 供货价; 无则退 SPU 审核通过时按 SKU 供货价聚合的最低价;
            // 两者皆空留 null 由下单侧显式拦截, 不得回退 spu.unit_price(建议零售价)
            detail.setSpuSupplyPrice(resolveSpuSupplyPrice(detail.getSkuSupplyPrice(),
                    spu == null ? null : spu.getSupplierPriceBegan()));

            result.add(detail);
        }

        return result;
    }

    /**
     * 解析 SPU 级供货价
     *
     * @param skuSupplyPrice      SKU 供货价, 可空
     * @param spuSupplyPriceBegan SPU 聚合供货价起始, 可空
     * @return SPU 级供货价, 无可取价时为 null
     */
    private static Money resolveSpuSupplyPrice(Money skuSupplyPrice, Money spuSupplyPriceBegan) {
        return skuSupplyPrice != null ? skuSupplyPrice : spuSupplyPriceBegan;
    }

    @Override
    public Long selectBySkuId(StoreGoodsSkuRpcQuery rpcQuery) {
        Long channelId = rpcQuery.getChannelId();
        Long storeId = rpcQuery.getStoreId();
        Long skuId = rpcQuery.getSkuId();
        if (channelId == null || skuId == null) {
            return null;
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setChannelId(channelId);
        query.setStoreId(storeId);
        query.setSkuId(skuId);
        query.setDataType(StoreGoodsEnum.Type.SKU);
        StoreGoodsDTO storeGoods = storeGoodsDomain.detail(query);
        if (storeGoods == null) return null;
        return storeGoods.getId();
    }

    @Override
    public List<ChannelGoodsRecordRpcVO> listListedRecords(ListedRecordRpcQuery rpcQuery) {
        List<Long> spuIds = rpcQuery.getSpuIds();
        Integer limit = rpcQuery.getLimit();
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.resetQueryList(limit);
        query.setSpuIdList(spuIds);
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setState(StoreGoodsEnum.State.LISTED);

        List<StoreGoodsDTO> storeGoodsList = storeGoodsRepository.page(query).getRecords();
        return TransferUtils.transfers(storeGoodsList, ChannelGoodsRecordRpcVO.class);
    }

    /**
     * 取铺货行关联的平台商品ID
     *
     * @param storeGoods 铺货行
     * @return 商品ID
     */
    private static Long resolveSpuId(StoreGoodsDTO storeGoods) {
        return storeGoods.getSpuId() != null ? storeGoods.getSpuId() : storeGoods.getGoodsId();
    }

    /**
     * 入参去空去重
     *
     * @param spuIds 商品 ID 列表
     * @return 去重后的非空商品 ID
     */
    private static List<Long> distinct(List<Long> spuIds) {
        return spuIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
    }

    @Override
    public List<Long> querySpuIdsByGoodsIds(StoreGoodsIdsRpcQuery rpcQuery) {
        if (rpcQuery == null) {
            return new ArrayList<>();
        }
        return storeGoodsDomain.querySpuIdsByGoodsIds(rpcQuery.getChannelId(), rpcQuery.getIdList());
    }

    @Override
    public List<Long> filterNotDistributedGoodsIds(ChannelGoodsRpcQuery rpcQuery) {
        return storeGoodsDomain.filterNotDistributedGoodsIds(rpcQuery.getChannelId(), rpcQuery.getSpuIdList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void selectStyleGoods(ChannelGoodsRpcQuery rpcQuery) {
        Long channelId = rpcQuery.getChannelId();
        List<Long> spuIdList = rpcQuery.getSpuIdList();
        if (CollUtil.isEmpty(spuIdList)) {
            return;
        }
        for (Long spuId : distinct(spuIdList)) {
            storeGoodsDomain.goodsDistributionIgnoreScope(channelId, spuId);
        }
    }

    @Override
    public int syncModelShopGoods(ModelShopSyncRpcReq req) {
        return storeGoodsDomain.syncModelShopGoods(req.getModelShopChannelId(), req.getChannelId(), req.getSpuIdList());
    }

    @Override
    public List<Long> queryChannelExistGoodsIds(ChannelGoodsRpcQuery rpcQuery) {
        return storeGoodsDomain.queryChannelExistGoodsIds(rpcQuery.getChannelId(), rpcQuery.getSpuIdList());
    }

    @Override
    public Long queryGoodsIdById(StoreGoodsRpcQuery rpcQuery) {
        return storeGoodsDomain.queryGoodsIdById(rpcQuery.getId(), rpcQuery.getChannelId());
    }

    @Override
    public void cancelSelected(CancelSelectedRpcReq req) {
        storeGoodsDomain.cancelSelected(req.getGoodsId(), req.getChannelId());
    }

    /**
     * 铺货 SPU 行转开放平台选品出参
     *
     * @param res 铺货 SPU 行
     * @return 铺货详情
     */
    private static StoreGoodsDetailRpcVO toChannelSelectedSpu(StoreGoodsRes res) {
        StoreGoodsDetailRpcVO vo = TransferUtils.transfer(res, StoreGoodsDetailRpcVO.class);
        vo.setDataType(StoreGoodsEnum.Type.SPU);
        StoreGoodsInfo info = res.getGoodsInfo();
        if (info != null) {
            vo.setSpuImg(info.getSpuImg());
            vo.setSpuName(info.getSpuName() == null ? res.getName() : info.getSpuName());
        } else {
            vo.setSpuName(res.getName());
        }
        vo.setState(res.getState());
        return vo;
    }

    @Override
    public List<Long> selectedChannelIds(SpuIdRpcReq req) {
        if (req == null || req.getSpuId() == null) {
            return List.of();
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setSpuIdList(List.of(req.getSpuId()));
        query.setDataType(StoreGoodsEnum.Type.SPU);
        return storeGoodsDomain.list(query).stream()
                .filter(row -> row.getChannelId() != null && row.getChannelId().equals(row.getStoreId()))
                .map(StoreGoodsDTO::getChannelId).distinct().toList();
    }
}
