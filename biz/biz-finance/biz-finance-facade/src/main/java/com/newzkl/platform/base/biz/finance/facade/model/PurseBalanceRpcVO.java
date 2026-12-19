package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 账户钱包余额快照
 */
@Data
public class PurseBalanceRpcVO implements Serializable {

    /** 账户id */
    private Long accountId;

    /** 钱包科目 */
    private PurseEnum.Type purseType;

    /** 当前余额 */
    private Money amount;

    /** 累计额度 */
    private Money totalAmount;

    /**
     * 算力余额
     * @ext 仅 COMPUTING 科目有值; 该科目 amount 出参已清空, 消费方取本字段
     */
    private Long computingNum;

    /**
     * 限时额度
     * @ext 可用总额取 amount; 本字段是其中带到期时间的部分, 不能重复相加
     */
    private Money termAmount;

    /**
     * 待入账金额
     * @ext 余额/CCI币科目取二期奖励计划待发放金额合计, 其余科目为 null
     */
    private Money pendingEntryAmount;

    /**
     * 提现中金额
     * @ext 仅余额科目返回, CCI币及其余科目为 null
     */
    private Money withdrawAuditingAmount;

    /**
     * 已提现金额
     * @ext 仅余额科目返回, CCI币及其余科目为 null
     */
    private Money withdrawPassedAmount;

    /**
     * 已使用金额
     * @ext 仅 CCI币科目返回, 口径为累计入账总额减当前余额
     */
    private Money usedAmount;
}