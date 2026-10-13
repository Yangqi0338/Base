package com.newzkl.platform.base.biz.ai.domain.pricing;

import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiMediaPriceRepository;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceCode;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * AI 媒体价格管理
 */
@Service
@RequiredArgsConstructor
public class AiMediaPriceDomain {

    private final AiMediaPriceRepository repository;

    /**
     * 查询全部价格配置
     *
     * @return 各档价格
     */
    public List<AiMediaPriceDTO> list() {
        return repository.list();
    }

    /**
     * 保存一个价格档位
     *
     * @param price 待保存配置
     */
    public void save(AiMediaPriceDTO price) {
        if (price == null || price.getCode() == null
                || Money.isNull(price.getModelCost()) || Money.isNull(price.getUnitPrice())
                || price.getModelCost().smallerThanZero() || price.getUnitPrice().smallerThanZero()) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "价格配置无效");
        }
        requireConfigured(price.getCode());
        if (repository.update(price) != 1) {
            throw new PlatformException(BaseErrorCode.NODATA.getCode(), "价格档位");
        }
    }

    /**
     * 获取已配置的价格档位
     *
     * @param code 档位编码
     * @return 价格配置
     */
    public AiMediaPriceDTO requireConfigured(AiMediaPriceCode code) {
        AiMediaPriceDTO price = repository.find(code);
        if (price == null || Money.isNull(price.getUnitPrice()) || Money.isNull(price.getModelCost())) {
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), "价格档位未配置: " + code);
        }
        return price;
    }
}
