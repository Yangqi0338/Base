package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiMediaPriceRepository;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.AiMediaPriceDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiMediaPriceDO;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;

/**
 * AI 媒体价格仓储实现
 */
@Repository
@RequiredArgsConstructor
public class AiMediaPriceRepositoryImpl implements AiMediaPriceRepository {

    private final AiMediaPriceDAO dao;

    @Override
    public List<AiMediaPriceDTO> list() {
        return Arrays.stream(AiEnum.MediaPriceCode.values())
                .map(code -> {
                    AiMediaPriceDTO price = find(code);
                    return price == null ? new AiMediaPriceDTO(code, Money.ZERO, Money.ZERO) : price;
                })
                .toList();
    }

    @Override
    public AiMediaPriceDTO find(AiEnum.MediaPriceCode code) {
        AiMediaPriceDO entity = dao.selectOne(new BaseLambdaQueryWrapper<AiMediaPriceDO>()
                .eq(AiMediaPriceDO::getPriceCode, code.name()));
        return entity == null ? null : toDTO(entity);
    }

    @Override
    public int save(AiMediaPriceDTO price) {
        String priceCode = price.getCode().name();
        AiMediaPriceDO entity = new AiMediaPriceDO();
        entity.setPriceCode(priceCode);
        entity.setModelCost(price.getModelCost());
        entity.setUnitPrice(price.getUnitPrice());
        boolean exists = dao.selectOne(new BaseLambdaQueryWrapper<AiMediaPriceDO>()
                .eq(AiMediaPriceDO::getPriceCode, priceCode)) != null;
        if (exists) {
            return dao.update(entity, new BaseLambdaQueryWrapper<AiMediaPriceDO>()
                    .eq(AiMediaPriceDO::getPriceCode, priceCode));
        }
        return dao.insert(entity);
    }

    private AiMediaPriceDTO toDTO(AiMediaPriceDO entity) {
        return new AiMediaPriceDTO(AiEnum.MediaPriceCode.valueOf(entity.getPriceCode()),
                entity.getModelCost(), entity.getUnitPrice());
    }
}
