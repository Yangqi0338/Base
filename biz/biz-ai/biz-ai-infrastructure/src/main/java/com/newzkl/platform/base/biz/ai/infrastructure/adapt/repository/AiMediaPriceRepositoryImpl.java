package com.newzkl.platform.base.biz.ai.infrastructure.adapt.repository;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiMediaPriceRepository;
import com.newzkl.platform.base.biz.ai.infrastructure.dao.AiMediaPriceDAO;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.AiMediaPriceDO;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * AI 媒体价格仓储实现
 */
@Repository
@RequiredArgsConstructor
public class AiMediaPriceRepositoryImpl extends RepositorySupport implements AiMediaPriceRepository {

    private final AiMediaPriceDAO dao;

    @Override
    public List<AiMediaPriceDTO> list() {
        Map<String, AiMediaPriceDO> configured = dao.selectList(new BaseLambdaQueryWrapper<>(AiMediaPriceDO.class))
                .stream().collect(Collectors.toMap(AiMediaPriceDO::getPriceCode, Function.identity(),
                        (first, second) -> first));
        return Arrays.stream(AiEnum.MediaPriceCode.values())
                .map(code -> {
                    AiMediaPriceDO entity = configured.get(code.name());
                    return entity == null ? new AiMediaPriceDTO(code, Money.ZERO, Money.ZERO) : toDTO(entity);
                })
                .toList();
    }

    @Override
    public AiMediaPriceDTO find(AiEnum.MediaPriceCode code) {
        AiMediaPriceDO entity = getOne(dao, dao.getLw(priceCodeQuery(code.name())));
        return entity == null ? null : toDTO(entity);
    }

    @Override
    public int save(AiMediaPriceDTO price) {
        String priceCode = price.getCode().name();
        AiMediaPriceDO entity = new AiMediaPriceDO();
        entity.setPriceCode(priceCode);
        entity.setModelCost(price.getModelCost());
        entity.setUnitPrice(price.getUnitPrice());
        AiMediaPriceQuery query = priceCodeQuery(priceCode);
        boolean exists = getOne(dao, dao.getLw(query)) != null;
        if (exists) {
            return dao.update(entity, dao.getLw(query));
        }
        return dao.insert(entity);
    }

    /**
     * 按价格档位编码构造查询条件
     *
     * @param priceCode 价格档位编码
     * @return 查询条件
     */
    private AiMediaPriceQuery priceCodeQuery(String priceCode) {
        AiMediaPriceQuery query = new AiMediaPriceQuery();
        query.setPriceCode(priceCode);
        return query;
    }

    private AiMediaPriceDTO toDTO(AiMediaPriceDO entity) {
        return new AiMediaPriceDTO(AiEnum.MediaPriceCode.valueOf(entity.getPriceCode()),
                entity.getModelCost(), entity.getUnitPrice());
    }
}
