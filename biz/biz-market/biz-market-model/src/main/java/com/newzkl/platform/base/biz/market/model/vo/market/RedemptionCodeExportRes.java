package com.newzkl.platform.base.biz.market.model.vo.market;

import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 兑换码导出出参
 */
@Data
public class RedemptionCodeExportRes implements Serializable {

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
     * 活动名称
     */
    private String activityName;

    /**
     * 套餐ID
     */
    private Long packageId;

    /**
     * 套餐名称
     */
    private String packageName;

    /**
     * 兑换开始时间
     */
    private LocalDateTime startTime;

    /**
     * 兑换截止时间
     */
    private LocalDateTime endTime;

    /**
     * 券码状态
     */
    private RedemptionCodeEnum.CodeState state;
}
