package com.newzkl.platform.base.biz.market.model.vo.market;

import com.newzkl.platform.base.biz.market.model.dto.market.RedemptionCodeBatchDTO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 兑换码批次出参
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RedemptionCodeBatchRes extends RedemptionCodeBatchDTO {

    /**
     * 已使用数量
     */
    private Long usedCount;

    /**
     * 已过期数量
     */
    private Long expiredCount;
}
