package com.newzkl.platform.base.biz.store.application;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.CancelSelectedRpcReq;
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRecordRpcVO;
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.DistributedGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.ListedRecordRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.ModelShopSyncRpcReq;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsIdsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsSkuRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.UpDownReq;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Map;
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
                detail.setSpuCode(spu.getCode());
                detail.setFreightTemplateId(spu.getFreightTemplateId());
                detail.setSpuState(spu.getState());
                detail.setSpuImg(spu.getImg());
                detail.setSpuName(spu.getName());
                detail.setChannelType(spu.getChannelType());
                detail.setOutSpuId(spu.getChannelType() != null ? String.valueOf(spu.getChannelType().getCode()) : null);
                detail.setSupplierId(spu.getAccountId());
            }

            // 补足 SKU 信息
            ApiSkuVO sku = skuMap.get(storeGoods.getSkuId());
            if (sku != null) {
                detail.setSkuImg(sku.getImg());
                detail.setBarCode(sku.getBarCode());
                detail.setSkuName(sku.getName());
                detail.setWeight(sku.getWeight() != null ? java.math.BigDecimal.valueOf(sku.getWeight()) : null);
                detail.setVolume(sku.getVolume() != null ? java.math.BigDecimal.valueOf(sku.getVolume()) : null);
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
    public StoreGoodsDetailRpcVO selectBySkuId(StoreGoodsSkuRpcQuery rpcQuery) {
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
        StoreGoodsDTO storeGoods = storeGoodsDomain.queryDistributionsByCondition(query);
        if (storeGoods == null) {
            return null;
        }
        StoreGoodsDetailRpcVO detail = TransferUtils.transfer(storeGoods, StoreGoodsDetailRpcVO.class);
        ApiSpuVO spu = goodsApi.spu(resolveSpuId(storeGoods));
        if (spu != null) {
            detail.setSpuCode(spu.getCode());
        }
        return detail;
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
        List<Long> spuIdList = storeGoodsList.stream()
                .map(StoreGoodsProvider::resolveSpuId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        List<ApiSpuVO> spuList = goodsApi.spuList(spuIdList);
        Map<Long, String> spuCodeMap = CollUtil.isEmpty(spuList) ? new HashMap<>() :
                spuList.stream()
                        .filter(spu -> spu.getId() != null && spu.getCode() != null)
                        .collect(Collectors.toMap(ApiSpuVO::getId, ApiSpuVO::getCode, (left, right) -> left));
        List<ChannelGoodsRecordRpcVO> result = new ArrayList<>(storeGoodsList.size());
        for (StoreGoodsDTO storeGoods : storeGoodsList) {
            ChannelGoodsRecordRpcVO record = TransferUtils.transfer(storeGoods, ChannelGoodsRecordRpcVO.class);
            record.setSpuCode(spuCodeMap.get(resolveSpuId(storeGoods)));
            result.add(record);
        }
        return result;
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
    public List<Long> filterNotDistributedGoodsIds(ChannelGoodsRpcQuery rpcQuery) {
        return storeGoodsDomain.filterNotDistributedGoodsIds(rpcQuery.getChannelId(), rpcQuery.getSpuIdList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void selectStyleGoods(ChannelGoodsRpcQuery rpcQuery) {
        Long channelId = rpcQuery.getChannelId();
        List<Long> goodsIdList = rpcQuery.getSpuIdList();
        if (CollUtil.isEmpty(goodsIdList)) {
            return;
        }
        for (Long goodsId : distinct(goodsIdList)) {
            storeGoodsDomain.goodsDistribution(channelId, goodsId);
        }
    }

    @Override
    public int syncModelShopGoods(ModelShopSyncRpcReq req) {
        return storeGoodsDomain.syncModelShopGoods(req.getModelShopChannelId(), req.getChannelId(), req.getGoodsIdList());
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
}
