package com.newzkl.platform.base.biz.market.model.query.market;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 兑换码批次分页查询
 */
@Data
public class RedemptionCodeBatchQuery extends PageQuery {

    /**
     * 活动名称
     * @ext 模糊匹配
     */
    private String activityName;

    /**
     * 关联词
     * @ext 模糊匹配
     */
    private String associationWord;

    /**
     * 关联类型
     */
    private RedemptionCodeEnum.RelationType relationType;

    /**
     * 适用对象
     */
    private AccountEnum.Identity applicableIdentity;

    /**
     * 批次状态
     */
    private RedemptionCodeEnum.BatchState state;

    /**
     * 兑换时间筛选起点
     * @ext 与批次兑换窗口有交集即命中
     */
    private LocalDateTime redeemStartTime;

    /**
     * 兑换时间筛选终点
     * @ext 与批次兑换窗口有交集即命中
     */
    private LocalDateTime redeemEndTime;
}
