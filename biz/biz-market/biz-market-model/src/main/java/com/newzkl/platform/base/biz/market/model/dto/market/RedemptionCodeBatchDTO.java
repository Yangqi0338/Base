package com.newzkl.platform.base.biz.market.model.dto.market;

import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 兑换码批次领域对象
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RedemptionCodeBatchDTO extends BaseDTO {

    /**
     * 活动名称
     */
    private String activityName;

    /**
     * 活动简称
     */
    private String activityShortName;

    /**
     * 活动说明
     */
    private String activityDescription;

    /**
     * 关联词
     * @ext 仅用于内部记录与列表筛选, 不参与业务规则
     */
    private String associationWord;

    /**
     * 关联类型
     */
    private RedemptionCodeEnum.RelationType relationType;

    /**
     * 关联ID
     * @ext 当前固定为服务套餐ID
     */
    private Long relationId;

    /**
     * 适用对象集合
     * @ext 必须是关联套餐可售范围的子集
     */
    private List<AccountEnum.Identity> applicableIdentities;

    /**
     * 兑换开始时间
     */
    private LocalDateTime startTime;

    /**
     * 兑换截止时间
     */
    private LocalDateTime endTime;

    /**
     * 生成数量
     */
    private Integer quantity;

    /**
     * 单账号使用限制
     * @ext 为空表示不限制
     */
    private Integer perAccountLimit;

    /**
     * 批次状态
     */
    private RedemptionCodeEnum.BatchState state;
}
