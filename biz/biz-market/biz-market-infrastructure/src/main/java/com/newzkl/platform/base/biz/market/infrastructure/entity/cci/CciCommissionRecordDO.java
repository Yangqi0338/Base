package com.newzkl.platform.base.biz.market.infrastructure.entity.cci;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

import java.math.BigDecimal;

/**
 * CCI 分佣记录 (一行一代)
 *
 * <p>订单支付完成后按邀请树向上追 4 代生成, 冗余比例/金额/代际/报单人/订单 id 便于追溯;
 * 幂等键 = orderNo+generation (唯一索引); 入账走 biz-finance 通用动账链路</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_order_generation", type = IndexTypeEnum.UNIQUE, fields = {"orderNo", "generation", "delFlag"}),
})
public class CciCommissionRecordDO extends BaseDO {

    /**
     * 分佣记录编号
     * @ext @BusinessCode 自动取号, 前缀 CCR
     */
    @BusinessCode(BusinessType.CCI_COMMISSION_RECORD)
    private String recordNo;

    /**
     * 订单ID
     */
    @Index
    private Long orderId;

    /**
     * 订单编号
     */
    @Index
    private String orderNo;

    /**
     * 活动ID
     */
    @Index
    private Long activityId;

    /**
     * 受益账号ID
     * @ext 该代际分佣的入账账户
     */
    @Index
    private Long benefitAccountId;

    /**
     * 报单人账号ID
     */
    private Long reporterAccountId;

    /**
     * 代际
     * @ext 0=报单人本人, 1-4=邀请树向上 1-4 代
     */
    private Integer generation;

    /**
     * 奖项名称
     */
    private String awardName;

    /**
     * 佣金比例 (%)
     */
    @ColumnType("decimal(5,2)")
    private BigDecimal commissionRate;

    /**
     * 余额奖励金额
     */
    private Money balanceAmount;

    /**
     * CCI 奖励个数
     */
    private Money cciAmount;

    /**
     * 入账状态
     */
    @Index
    private CciActivityEnum.CommissionState state;

    /**
     * 备注
     */
    private String remark;
}
