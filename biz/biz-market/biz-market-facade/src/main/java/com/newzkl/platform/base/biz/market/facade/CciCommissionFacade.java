package com.newzkl.platform.base.biz.market.facade;

import com.newzkl.platform.base.biz.market.facade.model.CciCommissionSumRpcQuery;
import com.newzkl.platform.base.common.core.model.money.Money;

/**
 * CCI 分佣记录对外契约
 *
 * <p>供钱包等服务域读分佣记录汇总 (平台钱包汇总「待入账金额」), 只读不写</p>
 *
 * @author noah
 */
public interface CciCommissionFacade {

    /**
     * 汇总全部用户待入账 (WAIT_ENTRY) 分佣金额
     *
     * <p>余额科目 sum 余额奖励合计, CCI 科目 sum CCI 奖励合计;
     * 仅开放余额与 CCI 两科目, 其余拒绝</p>
     *
     * @param query 汇总入参 (钱包科目编码)
     * @return 待入账金额合计, 无记录返回 0
     */
    Money sumPendingCommission(CciCommissionSumRpcQuery query);
}
