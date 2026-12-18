package com.newzkl.platform.base.biz.finance.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PurseExt;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;

/**
 * @author 客户账户
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class AccountPurseDO extends BaseDO {

    /**
     * 客户id
     */
    @Index
    private Long accountId;

    /**
     * 账户类型
     */
    @Index
    private PurseEnum.Type purseType;

    /**
     * 客户类型
     */
    @Index
    private PurseEnum.User accountType;

    /**
     * 账户余额
     */
    private Money amount;

    /**
     * 带期限的金额
     *
     * <p>列默认值必须为 0: 建户 insert 不初始化本字段, 默认 NULL 时自增 SQL
     * {@code term_amount = term_amount + N} 对 NULL 列结果仍为 NULL, 赠送增量静默丢失</p>
     */
    @ColumnDefault("0")
    private Money termAmount;

    /**
     * 冻结金额
     *
     * <p>组合支付冻结科目: 拉起支付时从 {@code amount} 划入 (总额不变), 回调成功扣减冻结真实出账,
     * 取消/支付超时解冻划回 {@code amount}; 恒有 {@code 0 <= frozenAmount <= amount}</p>
     *
     * <p>列默认值必须为 0: 建户 insert 不初始化本字段, 默认 NULL 时自增 SQL
     * {@code frozen_amount = frozen_amount + N} 对 NULL 列结果仍为 NULL, 冻结增量静默丢失</p>
     */
    @ColumnDefault("0")
    private Money frozenAmount;

    /**
     * 累计入账总额
     */
    private Money totalAmount;

    /**
     * 最早过期时间
     */
    private LocalDateTime expireTime;

    /**
     * 扩展
     */
    @JsonSerializable
    private PurseExt ext;
}