package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 限时金额 RPC 值对象
 *
 * @author KC
 */
@Data
public class TermAmountRpcVO implements Serializable {

    /**
     * 类型
     */
    private PurseEnum.TermType type;

    /**
     * 过期时间
     */
    private LocalDateTime time;

    /**
     * 金额
     */
    private Money amount;

    /**
     * 总金额
     */
    private Money totalAmount;
}
