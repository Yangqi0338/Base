package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SkuQuery;
import com.newzkl.platform.base.biz.goods.facade.model.SpuIdRpcQuery;

import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreBatchRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsIdsRpcQuery;
import com.newzkl.platform.base.biz.store.facade.model.StoreGoodsSkuRpcQuery;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.model.pallet.FreightCalcCommand;
import com.newzkl.platform.base.biz.order.model.pallet.FreightGoodsData;
import com.newzkl.platform.base.biz.order.model.pallet.FreightShipAreaInfo;
import com.newzkl.platform.base.biz.order.model.support.api.StoreRPCVO;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderSkuVO;
import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.*;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.constant.OrderErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * {@code OperatorApi} 的跨域实现
 *
 * <p>经 {@code OperatorFacade} 调 biz-account 的运营商能力。Base 当前为单体, facade 实现
 * ({@code OperatorFacadeProvider}) 与本类同上下文, 直接按接口注入即可;
 * 将来拆服务时改为远程 consumer, 本类与领域层零改动。</p>
 *
 * @author KC
 */
@Slf4j
@Component("orderGoodsApi")
public class GoodsApiImpl implements GoodsApi {

    @RpcReference
    private ISpuFacade spuFacade;

    @RpcReference
    private StoreGoodsFacade storeGoodsFacade;

    @RpcReference
    private StoreFacade storeFacade;

    @Override
    public List<ApiSkuVO> querySkuIdListByOutId(List<String> skuIdList) {
        SkuQuery skuQuery = new SkuQuery();
        skuQuery.setIdList(skuIdList.stream()
                .map(Long::valueOf)
                .collect(Collectors.toList()));
        return spuFacade.skuVOList(skuQuery);
    }

    @Override
    public List<ApiSpuVO> apiSpuVOList(Long accountId, List<Long> spuIdList) {
        // 系统级取数走 spuListByIds: 不经按登录身份装配的 querySpuPage(无登录态会报 NO_CLIENT),
        // 也不受其分页默认条数截断
        return spuFacade.spuListByIds(SpuIdRpcQuery.of(spuIdList));
    }

    /**
     * 按 SKU 查铺货
     */
    @Override
    public StoreGoodsDetailOutVO selectBySkuId(Long channelId, Long storeId, Long skuId) {
        StoreGoodsDetailRpcVO rpc = storeGoodsFacade.selectBySkuId(StoreGoodsSkuRpcQuery.of(channelId, storeId, skuId));
        if (rpc == null) {
            return null;
        }
        StoreGoodsDetailOutVO out = new StoreGoodsDetailOutVO();
        out.setId(rpc.getId());
        out.setGoodsId(rpc.getGoodsId());
        out.setSpuId(rpc.getSpuId());
        out.setSkuId(rpc.getSkuId());
        out.setMarketId(rpc.getMarketId());
        out.setDataType(rpc.getDataType());
        out.setStoreId(rpc.getStoreId());
        out.setChannelId(rpc.getChannelId());
        out.setGoodsState(rpc.getGoodsState());
        out.setSellNum(rpc.getSellNum());
        out.setSellPrice(rpc.getSellPrice());
        out.setUnitPrice(rpc.getUnitPrice());
        out.setSupplierPrice(rpc.getSupplierPrice());
        out.setSource(rpc.getSource());
        out.setExpand(rpc.getExpand());
        out.setSkuImg(rpc.getSkuImg());
        out.setBarCode(rpc.getBarCode());
        out.setSkuName(rpc.getSkuName());
        out.setWeight(rpc.getWeight());
        out.setVolume(rpc.getVolume());
        out.setSkuSupplyPrice(rpc.getSkuSupplyPrice());
        out.setOutSkuId(rpc.getOutSkuId());
        out.setBuyStartQty(rpc.getBuyStartQty());
        out.setSkuUnitPrice(rpc.getSkuUnitPrice());
        out.setSaleAttribute(rpc.getSaleAttribute());
        out.setSupplierId(rpc.getSupplierId());
        out.setFreightTemplateId(rpc.getFreightTemplateId());
        out.setSpuState(rpc.getSpuState() == null ? null : rpc.getSpuState().getCode());
        out.setSpuImg(rpc.getSpuImg());
        out.setSpuName(rpc.getSpuName());
        out.setOutSpuId(rpc.getOutSpuId());
        out.setChannelType(rpc.getChannelType() == null ? null : rpc.getChannelType().getCode());
        out.setSpuSupplyPrice(rpc.getSpuSupplyPrice());
        out.setBugNum(rpc.getBugNum());
        return out;
    }

    @Override
    public PlatformResult<OrderGoodsCheckV2Res> orderCheck(OrderGoodsCheckReq checkReq, List<GoodsVO> goodsList) {
        log.info("订单商品校验开始orderCheck,请求参数:{}", checkReq);
        ThrowsException.isTrue(Objects.isNull(goodsList) || goodsList.isEmpty(), BaseErrorCode.PARAM, "订单商品不能为空");
        // 按铺货记录主键批量回查, 供前台传商品级(SPU)行时定位 SKU 行
        List<Long> idList = goodsList.stream()
                .map(GoodsVO::getStoreGoodsId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, StoreGoodsDetailRpcVO> rowMap = idList.isEmpty() ? new HashMap<>()
                : storeGoodsFacade.listByIdList(StoreGoodsIdsRpcQuery.of(idList)).stream()
                .collect(Collectors.toMap(StoreGoodsDetailRpcVO::getId, it -> it, (a, b) -> a));

        List<StoreGoodsDetailRpcVO> storeGoods = new ArrayList<>(goodsList.size());
        for (GoodsVO goods : goodsList) {
            StoreGoodsDetailRpcVO row = resolveStoreSkuRow(checkReq, goods, rowMap.get(goods.getStoreGoodsId()));
            if (row == null) {
                log.info("goods信息:{}, 铺货记录不存在或非SKU行", goods);
                ThrowsException.exception(BaseErrorCode.PARAM, "SKU异常");
            }
            row.setBugNum(goods.getNum());
            storeGoods.add(row);
        }

        // 铺货行必须已上架: 平台下架/不可售/下架/待上架行不允许下单
        Optional<StoreGoodsDetailRpcVO> unlisted = storeGoods.stream()
                .filter(x -> StoreGoodsEnum.State.LISTED != StoreGoodsEnum.State.getState(x.getGoodsState()))
                .findFirst();
        unlisted.ifPresent(orderGoodsInfoVO -> ThrowsException.exception(
                OrderErrorCode.GOODS_NOT_LISTED, resolveSpuId(orderGoodsInfoVO)));

        // 是否有未上架的商品
        Optional<StoreGoodsDetailRpcVO> first = storeGoods.stream()
                .filter(x -> x.getSpuState() != SpuEnum.State.SALE).findFirst();
        first.ifPresent(orderGoodsInfoVO -> ThrowsException.exception(BaseErrorCode.PARAM.getCode(),
                "商品已下架,spuId为：" + resolveSpuId(orderGoodsInfoVO)));

        // 区分本地和外部商品
        List<OrderSkuVO> localGoods = new ArrayList<>();
        List<OrderSkuVO> outGoods = new ArrayList<>();
        storeGoods.forEach(x -> {
            Long spuId = resolveSpuId(x);
            if (x.getSupplierId() <= 10) {
                outGoods.add(new OrderSkuVO(spuId, x.getOutSpuId(), x.getSkuId(), x.getOutSkuId(), x.getBugNum(), x.getSupplierId(), ThirdPartyOrderEnum.PlatformTypeEnum.HUI_DING_HUO));
            } else {
                localGoods.add(new OrderSkuVO(spuId, null, x.getSkuId(), null, x.getBugNum(), x.getSupplierId(), ThirdPartyOrderEnum.PlatformTypeEnum.HUI_DING_HUO));
            }
        });

        // 构建运费计算命令
        List<FreightCalcCommand> freightCommands = buildFreightCalcCommands(checkReq, storeGoods);

        return PlatformResult.success(new OrderGoodsCheckV2Res(storeGoods, new HashMap<>(), localGoods, outGoods, freightCommands));
    }

    /**
     * 解析前台 SKU 对应的门店铺货 SKU 行
     *
     * <p>前台历史页面会传商品级(dataType=0)铺货行主键, 直接按主键取行会把 sku_id 落成 0、
     * store_sku_id 落成商品级行; 此时按入参 skuId 回查 SKU 级铺货行。</p>
     *
     * @param checkReq 下单校验请求
     * @param goods    前台商品项(铺货行ID + skuId + 数量)
     * @param row      按铺货行ID回查到的行, 可空
     * @return SKU 级铺货明细, 无法定位返回 null
     */
    private StoreGoodsDetailRpcVO resolveStoreSkuRow(OrderGoodsCheckReq checkReq, GoodsVO goods,
                                                     StoreGoodsDetailRpcVO row) {
        if (isSkuRow(row) && (goods.getSkuId() == null || goods.getSkuId().equals(row.getSkuId()))) {
            return row;
        }
        if (goods.getSkuId() == null) {
            return null;
        }
        Long channelId = checkReq.getChannelId() != null ? checkReq.getChannelId()
                : (row != null ? row.getChannelId() : checkReq.getStoreId());
        Long storeId = checkReq.getStoreId() != null ? checkReq.getStoreId()
                : (row != null ? row.getStoreId() : channelId);
        StoreGoodsDetailRpcVO skuRow = storeGoodsFacade.selectBySkuId(
                StoreGoodsSkuRpcQuery.of(channelId, storeId, goods.getSkuId()));
        if (skuRow == null) {
            return null;
        }
        // selectBySkuId 仅基础字段, 按主键回查补全 spu/sku 富化字段
        List<StoreGoodsDetailRpcVO> enriched = storeGoodsFacade.listByIdList(
                StoreGoodsIdsRpcQuery.of(List.of(skuRow.getId())));
        return enriched.isEmpty() ? null : enriched.get(0);
    }

    /**
     * 判断铺货行是否为 SKU 级(dataType=1)
     *
     * @param row 铺货行, 可空
     * @return true=SKU 级
     */
    private static boolean isSkuRow(StoreGoodsDetailRpcVO row) {
        return row != null && Objects.equals(StoreGoodsEnum.Type.SKU.getCode().intValue(), row.getDataType());
    }

    /**
     * 取铺货行关联的平台商品ID
     *
     * @param row 铺货行
     * @return spu.id, 缺失时回落 goods_id
     */
    private static Long resolveSpuId(StoreGoodsDetailRpcVO row) {
        return row.getSpuId() != null ? row.getSpuId() : row.getGoodsId();
    }

    /**
     * 构建运费计算命令
     */
    private List<FreightCalcCommand> buildFreightCalcCommands(OrderGoodsCheckReq checkReq, List<StoreGoodsDetailRpcVO> storeGoods) {
        // 按平台商品(spu.id)分组: 规格行 goods_id 指向父行主键, 不能再用 goods_id 当 spuId
        Map<Long, List<StoreGoodsDetailRpcVO>> spuGroup = storeGoods.stream()
                .filter(it -> resolveSpuId(it) != null)
                .collect(Collectors.groupingBy(GoodsApiImpl::resolveSpuId));

        List<FreightCalcCommand> commands = new ArrayList<>();
        spuGroup.forEach((spuId, goodsList) -> {
            StoreGoodsDetailRpcVO firstGoods = goodsList.get(0);

            // 计算商品运费数据
            BigDecimal goodsWeight = goodsList.stream()
                    .map(StoreGoodsDetailRpcVO::getWeight)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal goodsVolume = goodsList.stream()
                    .map(StoreGoodsDetailRpcVO::getVolume)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            Integer num = goodsList.stream()
                    .map(StoreGoodsDetailRpcVO::getBugNum)
                    .filter(Objects::nonNull)
                    .mapToInt(Integer::intValue)
                    .sum();

            // 解析 expand 字段
            String expand = firstGoods.getExpand();
            String channelType = "";
            String itemCode = "";
            if (StringUtils.isNotBlank(expand)) {
                try {
                    com.alibaba.fastjson2.JSONObject object = com.alibaba.fastjson2.JSONObject.parseObject(expand);
                    channelType = StringUtils.defaultString(object.getString("channelType"), "");
                    itemCode = StringUtils.defaultString(object.getString("itemCode"), "");
                } catch (Exception e) {
                    log.warn("解析商品expand字段失败，spuId={}", resolveSpuId(firstGoods), e);
                }
            }

            // 构建收货地址信息
            FreightShipAreaInfo shipArea = new FreightShipAreaInfo();
            shipArea.setProvince(checkReq.getShipProvince());
            shipArea.setCity(checkReq.getShipCity());
            shipArea.setDistrict(checkReq.getShipArea());
            shipArea.setProvinceCode(checkReq.getShipProvinceCode());
            shipArea.setCityCode(checkReq.getShipCityCode());
            shipArea.setDistrictCode(checkReq.getShipAreaCode());
            shipArea.setName(checkReq.getShipName());

            // 构建商品运费数据
            FreightGoodsData goodsData = new FreightGoodsData();
            goodsData.setNum(num);
            goodsData.setWeight(goodsWeight);
            goodsData.setVolume(goodsVolume);
            goodsData.setOutSpuId(firstGoods.getOutSpuId());
            goodsData.setOutSkuId(firstGoods.getOutSkuId());
            goodsData.setChannelType(channelType);
            goodsData.setItemCode(itemCode);
            goodsData.setSupplierId(firstGoods.getSupplierId());

            // 构建运费计算命令
            FreightCalcCommand command = new FreightCalcCommand();
            command.setSpuId(spuId);
            command.setTemplateId(firstGoods.getFreightTemplateId());
            command.setShipArea(shipArea);
            command.setGoodsData(goodsData);
            command.setSupplierId(firstGoods.getSupplierId());

            commands.add(command);
        });

        return commands;
    }


    /**
     * 批量查门店信息 (2026-09-15 接通: 经 biz-store StoreFacade, 订单列表店铺名/LOGO 富化)
     */
    @Override
    public List<StoreRPCVO> batchQueryStoreInfo(List<Long> storeIdList) {
        if (storeIdList == null || storeIdList.isEmpty()) {
            return List.of();
        }
        List<StoreInfoRpcVO> list = storeFacade.batchQueryStoreInfo(StoreBatchRpcQuery.of(storeIdList));
        return TransferUtils.transfers(list, StoreRPCVO.class);
    }
}
