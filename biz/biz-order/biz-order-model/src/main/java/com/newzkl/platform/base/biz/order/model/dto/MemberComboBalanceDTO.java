package com.newzkl.platform.base.biz.order.model.dto;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

/**
 * 会员组合支付可用余额快照
 *
 * <p>组合支付抵扣计算的数据源: 余额与 CCI 两科目的账户当前余额,
 * 以查询时点快照为准, 实扣以扣款动账结果为准</p>
 *
 * @author noah
 */
@Data
public class MemberComboBalanceDTO {

    /**
     * 余额账户当前余额
     */
    private Money balance;

    /**
     * CCI 账户当前余额
     */
    private Money cci;
}
