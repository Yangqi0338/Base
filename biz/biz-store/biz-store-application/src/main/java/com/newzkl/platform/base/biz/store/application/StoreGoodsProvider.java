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
        // 对外口径为平台商品ID(spu.id); 商品级行 goods_id 已改为自身铺货主键, 必须取 spu_id
        return CollUtil.map(distributionDetailList, StoreGoodsDTO::getSpuId, true);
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

        // 2. 提取 SPU ID 列表，批量查询 SPU (规格行 goodsId 指向父行主键, 平台商品ID 取 spuId)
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
                detail.setOutSpuId(spu.getChannelType() != null ? String.valueOf(spu.getChannelType().getCode()) : null);
                detail.setSupplierId(spu.getAccountId());
                // spu.unit_price 是建议零售价, 严禁充当供货价(96-R3); SPU 级供货价在 SKU 信息补足后统一解析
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
     * <p>取值口径: SKU 供货价最精确, 优先取; SKU 未配供货价时退 SPU 审核通过时按 SKU 供货价
     * 聚合的最低供货价({@link ApiSpuVO#getSupplierPriceBegan()}); 两者皆空返回 null,
     * 由下单侧显式拦截。禁止以建议零售价({@code spu.unit_price})冒充供货价。</p>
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
        return storeGoods == null ? null : TransferUtils.transfer(storeGoods, StoreGoodsDetailRpcVO.class);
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
     * @return spu.id, 存量行缺失时回落 goods_id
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
        return storeGoodsDomain.filterNotDistributedGoodsIds(rpcQuery.getChannelId(), rpcQuery.getGoodsIdList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void selectStyleGoods(ChannelGoodsRpcQuery rpcQuery) {
        Long channelId = rpcQuery.getChannelId();
        List<Long> goodsIdList = rpcQuery.getGoodsIdList();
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
        return storeGoodsDomain.queryChannelExistGoodsIds(rpcQuery.getChannelId(), rpcQuery.getGoodsIdList());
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
