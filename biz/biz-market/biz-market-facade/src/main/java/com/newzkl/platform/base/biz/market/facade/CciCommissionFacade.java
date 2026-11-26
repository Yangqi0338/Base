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
     * 汇总待入账 (WAIT_ENTRY) 分佣金额
     *
     * <p>余额科目 sum 余额奖励合计, CCI 科目 sum CCI 奖励合计;
     * 仅开放余额与 CCI 两科目, 其余拒绝;
     * accountId 为空时为全部用户的全平台汇总, 非空时为该受益人的个人汇总</p>
     *
     * @param query 汇总入参 (钱包科目编码 + 受益账号ID)
     * @return 待入账金额合计, 无记录返回 0
     */
    Money sumPendingCommission(CciCommissionSumRpcQuery query);
}
