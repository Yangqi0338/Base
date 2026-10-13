package com.newzkl.platform.base.biz.ai.domain.pricing;

import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.domain.adapt.repository.AiMediaPriceRepository;
import com.newzkl.platform.base.biz.ai.model.pricing.AiMediaPriceDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * AI 媒体价格管理
 */
@Service
@RequiredArgsConstructor
public class AiMediaPriceDomain {

    private final AiMediaPriceRepository repository;

    /**
     * 查询全部价格档位
     *
     * @return 各档价格, 库中未配置的档位以 0 返回
     */
    public List<AiMediaPriceDTO> list() {
        return repository.list();
    }

    /**
     * 查询指定价格档位
     *
     * @param code 档位编码
     * @return 价格配置, 库中未配置返回 null
     */
    public AiMediaPriceDTO query(AiEnum.MediaPriceCode code) {
        return repository.find(code);
    }

    /**
     * 保存价格档位
     *
     * <p>按档位编码逐条 upsert, 库中未配置新增, 已配置覆盖; 任一档位校验不通过则整批不保存</p>
     *
     * @param prices 待保存配置
     */
    @Transactional
    public void save(List<AiMediaPriceDTO> prices) {
        if (prices == null || prices.isEmpty()) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "价格配置不能为空");
        }
        for (AiMediaPriceDTO price : prices) {
            validate(price);
        }
        for (AiMediaPriceDTO price : prices) {
            if (repository.save(price) != 1) {
                throw new PlatformException(BaseErrorCode.NODATA.getCode(), "价格档位");
            }
        }
    }

    /**
     * 获取已配置的价格档位
     *
     * @param code 档位编码
     * @return 价格配置
     */
    public AiMediaPriceDTO requireConfigured(AiEnum.MediaPriceCode code) {
        AiMediaPriceDTO price = repository.find(code);
        if (price == null || Money.isNull(price.getUnitPrice()) || Money.isNull(price.getModelCost())) {
            throw new PlatformException(BaseErrorCode.SERVER.getCode(), "价格档位未配置: " + code);
        }
        return price;
    }

    /**
     * 校验价格配置
     *
     * @param price 价格配置
     */
    private void validate(AiMediaPriceDTO price) {
        if (price == null || price.getCode() == null
                || Money.isNull(price.getModelCost()) || Money.isNull(price.getUnitPrice())
                || price.getModelCost().smallerThanZero() || price.getUnitPrice().smallerThanZero()) {
            throw new PlatformException(BaseErrorCode.PARAM.getCode(), "价格配置无效");
        }
    }
}
