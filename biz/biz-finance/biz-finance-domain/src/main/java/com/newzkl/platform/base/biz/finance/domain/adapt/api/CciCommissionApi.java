package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;

/**
 * CCI 分佣域跨服务出站端口 (outbound port)
 *
 * @author noah
 */
public interface CciCommissionApi {

    /**
     * 汇总全部用户待入账 (WAIT_ENTRY) 分佣金额
     *
     * <p>平台钱包汇总「待入账金额」口径: 余额科目 sum 余额奖励合计, CCI 科目 sum CCI 奖励合计</p>
     *
     * @param purseType 钱包科目 (BALANCE / CCI)
     * @return 待入账金额合计, 无记录返回 0
     */
    Money sumPendingCommission(PurseEnum.Type purseType);
}
