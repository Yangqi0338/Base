package com.newzkl.platform.base.biz.goods.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 钱包额度信息 (跨域 finance PurseAmountRes 降级为 goods 本地 DTO)
 *
 * @author KC
 */
@Data
public class PurseAmountRes implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 账户ID
     */
    private Long accountId;

    /**
     * 钱包类型
     */
    private PurseEnum.Type purseType;

    /**
     * 账户类型
     */
    private PurseEnum.User accountType;

    /**
     * 剩余额度
     */
    private Money amount;

    /**
     * 总额度
     */
    private Money totalAmount;
}
