package com.newzkl.platform.base.biz.market.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.mybatis.handler.IEnumCommaListTypeHandler;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.RedemptionCodeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 兑换码批次(redemption_code_batch)持久化对象
 *
 * <p>存活动配置与状态; 库存为生成数量, 已使用与已过期数量按券码状态统计</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(autoResultMap = true)
@TableIndexes({
        // 到期任务按状态 + 截止时间扫描
        @TableIndex(name = "state_end_time", fields = {"state", "endTime"}),
        // 关联套餐反查批次
        @TableIndex(name = "relation_id", fields = {"relationId"})
})
public class RedemptionCodeBatchDO extends BaseDO {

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
    @ColumnType(length = 50)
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
     * 适用对象集合 (逗号拼接, 如 1001,1002)
     */
    @TableField(typeHandler = IEnumCommaListTypeHandler.class)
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
