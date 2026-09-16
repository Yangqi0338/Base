package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SkuQuery;

import com.newzkl.platform.base.biz.market.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.model.pallet.FreightCalcCommand;
import com.newzkl.platform.base.biz.order.model.pallet.FreightGoodsData;
import com.newzkl.platform.base.biz.order.model.pallet.FreightShipAreaInfo;
import com.newzkl.platform.base.biz.order.model.support.api.StoreRPCVO;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsInfoVO;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderSkuVO;
import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.model.StoreInfoRpcVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.*;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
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
 * <p>经 {@code OperatorFacade} 调 biz-account 的运营商能力。对等旧
 * {@code @DubboReference IOperatorFacade}: Base 当前为单体, facade 实现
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
        // 2026-09-15 接通: biz-goods ISpuFacade#spu 已迁 SPU 级装配 (SpuProvider),
        // 其内部 resetQueryList() 走不分页; accountId 参数字段保留契约, 与 new-scm 一致不参与查询
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setIdList(spuIdList);
        return spuFacade.spu(spuQuery);
    }

    @Override
    public List<DistributionDetailVO> queryDistributionDetailByIds(List<Long> distributionIds) {
        return List.of();
    }

    /**
     * 按 SKU 查铺货 (2026-09-15 接通: 经 biz-market StoreGoodsFacade#selectBySkuId,
     * RPC 出参 Money/枚举 转 分/码值, 对齐 OutVO 旧契约)
     */
    @Override
    public StoreGoodsDetailOutVO selectBySkuId(Long channelId, Long storeId, Long skuId) {
        StoreGoodsDetailRpcVO rpc = storeGoodsFacade.selectBySkuId(channelId, storeId, skuId);
        if (rpc == null) {
            return null;
        }
        StoreGoodsDetailOutVO out = new StoreGoodsDetailOutVO();
        out.setId(rpc.getId());
        out.setGoodsId(rpc.getGoodsId());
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
        out.setSalePriceRate(rpc.getSalePriceRate());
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
        Map<Long, Integer> skuNum = goodsList.stream().collect(Collectors.toMap(GoodsVO::getStoreGoodsId, GoodsVO::getNum));
        List<Long> idList = goodsList.stream().map(GoodsVO::getStoreGoodsId).collect(Collectors.toList());
        List<StoreGoodsDetailRpcVO> storeGoods = storeGoodsFacade.listByIdList(idList);

        // 校验选品或铺货
        if (goodsList.size() != storeGoods.size()) {
            log.info("goods信息:{},orderGoodsInfos信息:{}", goodsList, storeGoods);
            ThrowsException.exception(BaseErrorCode.PARAM, "SKU异常");
        }
        storeGoods.forEach(x -> x.setBugNum(skuNum.get(x.getId())));

        // 是否有未上架的商品
        Optional<StoreGoodsDetailRpcVO> first = storeGoods.stream().filter(x -> x.getSpuState() != SpuEnum.State.SALE).findFirst();
        first.ifPresent(orderGoodsInfoVO -> ThrowsException.exception(BaseErrorCode.PARAM.getCode(), "商品已下架,spuId为：" + orderGoodsInfoVO.getGoodsId()));

        // 区分本地和外部商品
        List<OrderSkuVO> localGoods = new ArrayList<>();
        List<OrderSkuVO> outGoods = new ArrayList<>();
        storeGoods.forEach(x -> {
            if (x.getSupplierId() <= 10) {
                outGoods.add(new OrderSkuVO(x.getGoodsId(), x.getOutSpuId(), x.getSkuId(), x.getOutSkuId(), skuNum.get(x.getId()), x.getSupplierId(), ThirdPartyOrderEnum.PlatformTypeEnum.HUI_DING_HUO));
            } else {
                localGoods.add(new OrderSkuVO(x.getGoodsId(), null, x.getSkuId(), null, skuNum.get(x.getId()), x.getSupplierId(), ThirdPartyOrderEnum.PlatformTypeEnum.HUI_DING_HUO));
            }
        });

        // 构建运费计算命令
        List<FreightCalcCommand> freightCommands = buildFreightCalcCommands(checkReq, storeGoods);

        return PlatformResult.success(new OrderGoodsCheckV2Res(storeGoods, new HashMap<>(), localGoods, outGoods, freightCommands));
    }

    /**
     * 构建运费计算命令
     */
    private List<FreightCalcCommand> buildFreightCalcCommands(OrderGoodsCheckReq checkReq, List<StoreGoodsDetailRpcVO> storeGoods) {
        // 按 SPU 分组
        Map<Long, List<StoreGoodsDetailRpcVO>> spuGroup = storeGoods.stream()
                .collect(Collectors.groupingBy(StoreGoodsDetailRpcVO::getGoodsId));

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
                    log.warn("解析商品expand字段失败，spuId={}", firstGoods.getGoodsId(), e);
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
        List<StoreInfoRpcVO> list = storeFacade.batchQueryStoreInfo(storeIdList);
        return TransferUtils.transfers(list, StoreRPCVO.class);
    }
}