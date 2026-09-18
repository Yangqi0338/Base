package com.newzkl.platform.base.biz.account.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 钱包余额结果
 *
 * <p>迁移: 跨域 finance 结构 {@code com.zkl.scm.finance.rpc.model.purse.res.PurseAmountRes}
 * 降级为 account 本地端口 DTO。</p>
 *
 * @author KC
 */
@Data
public class PurseAmountRes implements Serializable {

    /**
     * 账户ID
     */
    private Long accountId;

    /**
     * 钱包类型
     */
    private PurseEnum.Type purseType;

    /**
     * 账户余额
     */
    private Money amount;

    /**
     * 账户总额
     */
    private Money totalAmount;
}
