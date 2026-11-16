package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * 商品高毛利标签派生
 */
@Service
@RequiredArgsConstructor
public class HighMarginTagDomain {
    /**
     * 预计毛利率下限 30%
     */
    private static final BigDecimal MIN_PROFIT_RATE = BigDecimal.valueOf(30);
    /**
     * 百分比换算基数
     */
    private static final BigDecimal PERCENT_BASE = BigDecimal.valueOf(100);
    /**
     * 预计毛利额下限 20 元
     */
    private static final Money MIN_PROFIT_AMOUNT = Money.of("20");

    private final SpuRepository spuRepository;

    /**
     * 批量派生高毛利标签
     *
     * @param spuIds 平台商品主键
     * @return 高毛利标签，任一 SKU 达标即返回
     */
    public List<SpuTagDTO> derive(List<Long> spuIds) {
        if (spuIds == null || spuIds.isEmpty()) {
            return List.of();
        }
        List<Long> ids = spuIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        SkuQuery query = new SkuQuery();
        query.setSpuIdList(ids);
        return spuRepository.skuVOList(query).stream()
                .filter(HighMarginTagDomain::highMargin)
                .map(SkuDTO::getSpuId)
                .filter(Objects::nonNull)
                .distinct()
                .map(HighMarginTagDomain::toTag)
                .toList();
    }

    /**
     * 判断单个 SKU 是否达到高毛利标准
     *
     * <p>预计毛利额 = 建议零售价 − 采购价, 预计毛利率 = 毛利额 ÷ 建议零售价;
     * 价格缺失或非正时不参与判定, 避免缺失价格被算成高毛利</p>
     *
     * @param sku SKU 价格事实
     * @return 毛利率不低于 30% 且毛利额大于 20 元
     */
    private static boolean highMargin(SkuDTO sku) {
        Money retailPrice = sku.getUnitPrice();
        Money purchasePrice = sku.getSupplyPrice();
        if (Money.isNull(retailPrice) || Money.isNull(purchasePrice)
                || !retailPrice.greaterThanZero() || !purchasePrice.greaterThanZero()) {
            return false;
        }
        Money profit = retailPrice.subtract(purchasePrice);
        return profit.greaterThan(MIN_PROFIT_AMOUNT) && rateReached(profit, retailPrice);
    }

    private static boolean rateReached(Money profit, Money retailPrice) {
        return BigDecimal.valueOf(profit.getCent()).multiply(PERCENT_BASE)
                .compareTo(BigDecimal.valueOf(retailPrice.getCent()).multiply(MIN_PROFIT_RATE)) >= 0;
    }

    private static SpuTagDTO toTag(Long spuId) {
        SpuTagDTO tag = new SpuTagDTO();
        tag.setSpuId(spuId);
        tag.setTagCode(SpuTagDefinition.HIGH_MARGIN);
        return tag;
    }
}
