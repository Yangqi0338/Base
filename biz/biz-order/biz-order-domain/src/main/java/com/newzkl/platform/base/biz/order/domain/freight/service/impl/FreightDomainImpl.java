package com.newzkl.platform.base.biz.order.domain.freight.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.freight.FreightDomain;
import com.newzkl.platform.base.biz.order.domain.freight.repository.FreightTemplateRepository;
import com.newzkl.platform.base.biz.order.domain.spi.OrderPalletSpi;
import com.newzkl.platform.base.biz.order.model.pallet.*;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ExpressEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreePostConditionVO;
import com.newzkl.platform.base.common.ddd.model.vo.RegionVO;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;

/**
 * 运费领域服务实现
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FreightDomainImpl implements FreightDomain {

    private final FreightTemplateRepository freightTemplateRepository;

    /**
     * SPI 加载的订单货盘处理器
     */
    private OrderPalletSpi orderPalletApi;

    /**
     * 初始化 SPI
     */
    @PostConstruct
    public void init() {
        ServiceLoader<OrderPalletSpi> loader = ServiceLoader.load(OrderPalletSpi.class);
        for (OrderPalletSpi api : loader) {
            this.orderPalletApi = api;
            log.info("加载 OrderPalletSpi 实现：{}", api.getClass().getName());
            break;
        }

        if (this.orderPalletApi == null) {
            log.warn("未找到 OrderPalletSpi 实现，第三方货盘运费计算将不可用");
        }
    }

    // ==================== 运费模板管理 ====================

    @Override
    public Long freightTemplateSave(FreightTemplateReq req) {
        FreightTemplateDTO freightTemplate = TransferUtils.transfer(req, FreightTemplateDTO.class);
        freightTemplate.init();
        return freightTemplateRepository.save(freightTemplate);
    }

    @Override
    public FreightTemplateDTO freightTemplate(Long templateId) {
        return freightTemplateRepository.findById(templateId);
    }

    @Override
    public void freightTemplateEdit(FreightTemplateReq req) {
        FreightTemplateDTO freightTemplate = TransferUtils.transfer(req, FreightTemplateDTO.class);
        freightTemplate.init();
        freightTemplateRepository.update(freightTemplate);
    }

    @Override
    public void freightTemplateDelete(List<Long> idList) {
        freightTemplateRepository.deleteByIds(idList);
    }

    @Override
    public Page<FreightTemplateVO> freightTemplatePage(FreightTemplateQuery query) {
        return freightTemplateRepository.page(query);
    }

    // ==================== 运费计算 ====================

    @Override
    public Money calculateFreight(FreightCalcCommand command) {
        Long templateId = command.getTemplateId();

        // 第三方货盘运费计算
        if (templateId == SpuEnum.SpuChannelSource.HDH.getCode().longValue()) {
            return calculatePalletFreight(command);
        }

        // 本地运费模板计算
        return calculateLocalFreight(command);
    }

    @Override
    public Map<Long, Money> batchCalculateFreight(List<FreightCalcCommand> commands) {
        Map<Long, Money> freightMap = new HashMap<>();

        for (FreightCalcCommand command : commands) {
            try {
                Money freight = calculateFreight(command);
                freightMap.put(command.getSpuId(), freight);
            } catch (Exception e) {
                log.error("计算运费失败，spuId={}", command.getSpuId(), e);
                freightMap.put(command.getSpuId(), Money.ZERO);
            }
        }

        return freightMap;
    }

    /**
     * 第三方货盘运费计算
     */
    private Money calculatePalletFreight(FreightCalcCommand command) {
        if (orderPalletApi == null) {
            log.warn("OrderPalletSpi 未加载，返回零运费");
            return Money.ZERO;
        }

        try {
            // 构建运费计算请求
            PalletFreightRequest request = new PalletFreightRequest();
            request.setProvince(command.getShipArea().getProvince());
            request.setCity(command.getShipArea().getCity());
            request.setDistrict(command.getShipArea().getDistrict());
            request.setShipName(command.getShipArea().getName());

            PalletFreightSkuItem skuItem = new PalletFreightSkuItem();
            skuItem.setOutSpuId(command.getGoodsData().getOutSpuId());
            skuItem.setOutSkuId(command.getGoodsData().getOutSkuId());
            skuItem.setChannelType(command.getGoodsData().getChannelType());
            skuItem.setItemCode(command.getGoodsData().getItemCode());
            skuItem.setNum(command.getGoodsData().getNum());
            request.setSkuList(List.of(skuItem));

            // 调用 SPI 计算运费
            PalletFreightResult result = orderPalletApi.calculateFreight(request);

            if (result == null || result.getFreightAmount() == null) {
                return Money.ZERO;
            }

            return result.getFreightAmount();
        } catch (Exception e) {
            log.error("调用第三方货盘计算运费失败，spuId={}", command.getSpuId(), e);
            return Money.ZERO;
        }
    }

    /**
     * 本地运费模板计算
     */
    private Money calculateLocalFreight(FreightCalcCommand command) {
        FreightTemplateDTO template = freightTemplateRepository.findById(command.getTemplateId());
        if (template == null) {
            log.warn("运费模板不存在，templateId={}", command.getTemplateId());
            return Money.ZERO;
        }

        // 包邮
        if (template.getFreePost() == CommonEnum.YesOrNo.YES) {
            return Money.ZERO;
        }

        // 匹配地区规则
        RegionVO matchedRegion = matchRegion(template.getRegionSpec(), command.getShipArea());
        if (matchedRegion == null || matchedRegion.getType() == ExpressEnum.RegionType.NONE) {
            log.warn("不支持配送，spuId={}", command.getSpuId());
            return Money.ZERO;
        }

        // 计算运费
        return calculate(template.getPricingManner(), matchedRegion, command.getGoodsData());
    }

    /**
     * 匹配地区规则
     */
    private RegionVO matchRegion(List<RegionVO> regions, FreightShipAreaInfo shipArea) {
        if (regions == null || shipArea == null) {
            return null;
        }

        for (RegionVO region : regions) {
            // 匹配区
            if (CollUtil.contains(region.getRegion(), shipArea.getDistrictCode())) {
                return region;
            }
            // 匹配市
            if (CollUtil.contains(region.getCity(), shipArea.getCityCode())) {
                return region;
            }
            // 匹配省
            if (CollUtil.contains(region.getProvince(), shipArea.getProvinceCode())) {
                return region;
            }
        }

        return null;
    }

    /**
     * 计算运费
     */
    private Money calculate(ExpressEnum.PriceType pricingManner, RegionVO region, FreightGoodsData goodsData) {
        if (region == null) {
            return Money.ZERO;
        }

        BigDecimal count = switch (pricingManner) {
            case NUMBER -> new BigDecimal(goodsData.getNum());
            case WEIGHT -> goodsData.getWeight();
            case VOLUME -> goodsData.getVolume();
        };

        // 首件之内则返回首费
        if (region.getFirstPiece().compareTo(count) >= 0) {
            return region.getFirstAmount();
        }

        // 计算续费
        BigDecimal extraPieces = count.subtract(region.getFirstPiece());
        BigDecimal extraUnits = extraPieces.divide(region.getSecondPiece(), 0, java.math.RoundingMode.UP);
        return region.getFirstAmount().add(region.getSecondAmount().multiply(extraUnits.intValue()));
    }
}