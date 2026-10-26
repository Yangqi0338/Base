package com.newzkl.platform.base.biz.finance.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;

/**
 * @author 账户变动记录
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class AccountPurseAlterRecordDO extends BaseDO {

    /**
     * 客户id
     */
    @Index
    private Long accountId;

    /**
     * 客户类型
     */
    @Index
    private PurseEnum.User accountType;

    /**
     * 账户类型
     */
    @Index
    private PurseEnum.Type purseType;

    /**
     * 分润修改类型
     */
    private EarningsEnum.PurseAlterTypeEnum earningAlterType;

    /**
     * 变动类型
     */
    @Index
    private PurseEnum.AlterType alterType;

    /**
     * 金额
     */
    private Money amount;

    /**
     * 关联记录id (数值主键, 如 spuId)
     */
    @Index
    private Long joinRecordId;

    /**
     * 关联记录键
     */
    @Index
    private String joinRecordKey;

    /**
     * 备注或记录
     */
    private String remark;
}