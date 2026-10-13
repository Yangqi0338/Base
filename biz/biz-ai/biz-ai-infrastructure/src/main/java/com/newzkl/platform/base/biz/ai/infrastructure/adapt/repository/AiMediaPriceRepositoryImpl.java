package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiMediaPriceRepository;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.AiMediaPriceDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiMediaPriceDO;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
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
        return Arrays.stream(AiEnum.MediaPriceCode.values()).map(this::find).toList();
    }

    @Override
    public AiMediaPriceDTO find(AiEnum.MediaPriceCode code) {
        AiMediaPriceDO entity = dao.selectOne(new BaseLambdaQueryWrapper<AiMediaPriceDO>()
                .eq(AiMediaPriceDO::getPriceCode, code.name()));
        if (entity == null) {
            entity = new AiMediaPriceDO();
            entity.setPriceCode(code.name());
            entity.setModelCost(code.getInitialModelCost());
            entity.setUnitPrice(code.getInitialUnitPrice());
            try {
                dao.insert(entity);
            } catch (DuplicateKeyException e) {
                entity = dao.selectOne(new BaseLambdaQueryWrapper<AiMediaPriceDO>()
                        .eq(AiMediaPriceDO::getPriceCode, code.name()));
                if (entity == null) {
                    throw e;
                }
            }
        }
        return toDTO(entity);
    }

    @Override
    public int update(AiMediaPriceDTO price) {
        AiMediaPriceDO entity = new AiMediaPriceDO();
        entity.setModelCost(price.getModelCost());
        entity.setUnitPrice(price.getUnitPrice());
        return dao.update(entity, new BaseLambdaQueryWrapper<AiMediaPriceDO>()
                .eq(AiMediaPriceDO::getPriceCode, price.getCode().name()));
    }

    private AiMediaPriceDTO toDTO(AiMediaPriceDO entity) {
        return new AiMediaPriceDTO(AiEnum.MediaPriceCode.valueOf(entity.getPriceCode()),
                entity.getModelCost(), entity.getUnitPrice());
    }
}
