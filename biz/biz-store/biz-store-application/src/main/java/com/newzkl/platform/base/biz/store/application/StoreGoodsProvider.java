package com.newzkl.platform.base.biz.store.application;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.store.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.store.domain.storeGoods.StoreGoodsDomain;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.ChannelGoodsRecordVO;
import com.newzkl.platform.base.biz.store.facade.model.UpDownReq;
import com.newzkl.platform.base.biz.store.model.dto.distribution.ChannelGoodsRecordDTO;
import com.newzkl.platform.base.biz.store.model.dto.distribution.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.distribution.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.rpc.distribution.DistributionRandomRPCVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsRandomRpcRes;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StoreGoodsProvider implements StoreGoodsFacade {

    /**
     * 批量查询的分批条数
     */
    private static final int BATCH_SIZE = 200;

    /**
     * 单次查询返回条数上限
     */
    private static final int MAX_QUERY_LIMIT = 200;

    private final StoreGoodsDomain distributionDomain;
    private final GoodsApi goodsApi;

    @Override
    public void upDownEvent(UpDownReq req) {
        distributionDomain.upDownEvent(req.getEnable(), req.getSpuIdList());
    }

    @Override
    public List<Long> getDistributedGoodsIdList(Long channelId) {
        List<StoreGoodsDTO> distributionDetailList = distributionDomain.getDistributionDetailList(channelId, null, true);
        return CollUtil.map(distributionDetailList, StoreGoodsDTO::getGoodsId, true);
    }

    @Override
    public List<StoreGoodsDetailRpcVO> listByIdList(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return new ArrayList<>();
        }

        // 1. 查询铺货表数据
        List<StoreGoodsDTO> storeGoodsList = distributionDomain.getByIds(idList);
        if (CollUtil.isEmpty(storeGoodsList)) {
            return new ArrayList<>();
        }

        // 2. 提取 SPU ID 列表，批量查询 SPU
        List<Long> spuIdList = storeGoodsList.stream()
                .map(StoreGoodsDTO::getGoodsId)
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
            ApiSpuVO spu = spuMap.get(storeGoods.getGoodsId());
            if (spu != null) {
                detail.setFreightTemplateId(spu.getFreightTemplateId());
                detail.setSpuState(spu.getState());
                detail.setSpuImg(spu.getImg());
                detail.setSpuName(spu.getName());
                detail.setChannelType(spu.getChannelType());
                detail.setOutSpuId(spu.getChannelType() != null ? String.valueOf(spu.getChannelType().getCode()) : null);
                detail.setSupplierId(spu.getAccountId());
                detail.setSpuSupplyPrice(spu.getUnitPrice());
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
                    // 落库口径: JSON 数组串, 供订单侧 sku_order.sku_sale_attribute (json 列) 直存
                    detail.setSaleAttributeJson(JSONUtil.toJsonStr(sku.getSaleAttribute()));
                }
            }

            result.add(detail);
        }

        return result;
    }

    @Override
    public StoreGoodsDetailRpcVO selectBySkuId(Long channelId, Long storeId, Long skuId) {
        if (channelId == null || skuId == null) {
            return null;
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setChannelId(channelId);
        query.setStoreId(storeId);
        query.setSkuId(skuId);
        query.setDataType(StoreGoodsEnum.Type.SKU);
        StoreGoodsDTO storeGoods = distributionDomain.queryDistributionsByCondition(query);
        return storeGoods == null ? null : TransferUtils.transfer(storeGoods, StoreGoodsDetailRpcVO.class);
    }

    @Override
    public Map<Long, List<StoreGoodsRandomRpcRes>> queryRandomDistributionByStoreIdList(List<Long> storeIdList, Integer limitNum) {
        if (CollUtil.isEmpty(storeIdList) || limitNum == null) {
            return Collections.emptyMap();
        }
        Map<Long, List<DistributionRandomRPCVO>> sourceMap =
                distributionDomain.queryRandomDistributionByStoreIdList(storeIdList, limitNum);
        if (CollUtil.isEmpty(sourceMap)) {
            return Collections.emptyMap();
        }
        Map<Long, List<StoreGoodsRandomRpcRes>> result = new HashMap<>(sourceMap.size());
        sourceMap.forEach((storeId, list) ->
                result.put(storeId, TransferUtils.transfers(list, StoreGoodsRandomRpcRes.class)));
        return result;
    }

    @Override
    public List<ChannelGoodsRecordVO> listListedRecords(List<Long> spuIds, Integer limit) {
        if (CollUtil.isEmpty(spuIds)) {
            return new ArrayList<>();
        }
        List<Long> distinctList = distinct(spuIds);
        int safeLimit = safeLimit(limit);
        List<ChannelGoodsRecordVO> result = new ArrayList<>();
        for (int i = 0; i < distinctList.size(); i += BATCH_SIZE) {
            List<Long> batch = distinctList.subList(i, Math.min(i + BATCH_SIZE, distinctList.size()));
            List<ChannelGoodsRecordDTO> records = distributionDomain.listListedRecords(batch, safeLimit);
            if (CollUtil.isNotEmpty(records)) {
                result.addAll(TransferUtils.transfers(records, ChannelGoodsRecordVO.class));
            }
        }
        return result;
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

    /**
     * 条数钳制（空值或超出上限时取上限）
     *
     * @param limit 原始条数
     * @return 钳制后的条数
     */
    private static int safeLimit(Integer limit) {
        return (limit == null || limit <= 0 || limit > MAX_QUERY_LIMIT) ? MAX_QUERY_LIMIT : limit;
    }

    @Override
    public List<Long> filterNotDistributedGoodsIds(Long channelId, List<Long> goodsIdList) {
        return distributionDomain.filterNotDistributedGoodsIds(channelId, goodsIdList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void selectStyleGoods(Long channelId, List<Long> goodsIdList) {
        if (CollUtil.isEmpty(goodsIdList)) {
            return;
        }
        for (Long goodsId : distinct(goodsIdList)) {
            distributionDomain.goodsDistribution(channelId, goodsId);
        }
    }

    @Override
    public int syncModelShopGoods(Long modelShopChannelId, Long channelId, List<Long> goodsIdList) {
        return distributionDomain.syncModelShopGoods(modelShopChannelId, channelId, goodsIdList);
    }

    @Override
    public List<Long> queryChannelExistGoodsIds(Long channelId, List<Long> goodsIdList) {
        return distributionDomain.queryChannelExistGoodsIds(channelId, goodsIdList);
    }

    @Override
    public Long queryGoodsIdById(Long id, Long channelId) {
        return distributionDomain.queryGoodsIdById(id, channelId);
    }

    @Override
    public void cancelSelected(Long goodsId, Long channelId) {
        distributionDomain.cancelSelected(goodsId, channelId);
    }
}
