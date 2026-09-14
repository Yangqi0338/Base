package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SkuQuery;

import com.newzkl.platform.base.biz.market.facade.StoreGoodsFacade;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.model.pallet.FreightCalcCommand;
import com.newzkl.platform.base.biz.order.model.pallet.FreightGoodsData;
import com.newzkl.platform.base.biz.order.model.pallet.FreightShipAreaInfo;
import com.newzkl.platform.base.biz.order.model.support.api.StoreRPCVO;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckRes;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderGoodsCheckV2Res;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderSkuVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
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
        // provider 缺口: biz-goods ISpuFacade 仅迁 SKU 级 skuVOList, 未迁 SPU 级 apiSpuVOList
        // 见 rebuild/docs/planning/deferred-issues.md; biz-goods 补齐后接回真实调用
        throw new UnsupportedOperationException(
                "GoodsSpuApi.apiSpuVOList 待 biz-goods 域补齐 ISpuFacade SPU 级查询后实现");
    }

    @Override
    public List<DistributionDetailVO> queryDistributionDetailByIds(List<Long> distributionIds) {
        return List.of();
    }

    @Override
    public StoreGoodsDetailOutVO selectBySkuId(Long channelId, Long storeId, Long skuId) {
        return null;
    }

    @Override
    public PlatformResult<OrderGoodsCheckRes> orderCheck(OrderGoodsCheckReq checkReq, List<GoodsVO> goodsList) {
        return null;
    }

    @Override
    public PlatformResult<OrderGoodsCheckV2Res> orderCheckV2(OrderGoodsCheckReq checkReq, List<GoodsVO> goodsList) {
        log.info("订单商品校验开始orderGoodsCheckV2,请求参数:{}", checkReq);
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

    @Override
    public PlatformResult<OrderGoodsCheckRes> checkShip(OrderGoodsCheckReq checkReq, List<GoodsVO> goodsList) {
        return null;
    }

    @Override
    public List<StoreRPCVO> batchQueryStoreInfo(List<Long> storeIdList) {
        return List.of();
    }
}