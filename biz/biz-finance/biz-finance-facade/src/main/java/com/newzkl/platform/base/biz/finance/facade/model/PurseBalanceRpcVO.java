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
     * 赠送次数余额
     * @ext 仅 BLOCK_CHAIN 科目有值; 链账户双槽位出参已拆槽: amount 为基础次数,
     * 本字段为赠送次数 (1 分 = 1 次), 可用上链次数 = amount + 本字段
     */
    private Money termAmount;
}