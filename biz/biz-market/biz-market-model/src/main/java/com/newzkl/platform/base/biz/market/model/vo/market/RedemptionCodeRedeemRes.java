package com.newzkl.platform.base.biz.market.model.vo.market;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 兑换码核销出参
 */
@Data
public class RedemptionCodeRedeemRes implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 券码
     */
    private String code;

    /**
     * 批次ID
     */
    private Long batchId;

    /**
     * 套餐ID
     */
    private Long packageId;

    /**
     * 套餐名称
     */
    private String packageName;

    /**
     * 等级ID
     */
    private Long levelId;

    /**
     * 等级名称
     */
    private String levelName;

    /**
     * 权益到期时间
     * @ext 重复提交已使用券码时为空, 不重复查询权益
     */
    private LocalDateTime entitlementEndTime;
}
