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
     * 汇总待入账 (WAIT_ENTRY) 分佣金额
     *
     * <p>钱包「待入账金额」口径: 余额科目 sum 余额奖励合计, CCI 科目 sum CCI 奖励合计;
     * accountId 为空时为全部用户的全平台汇总 (平台钱包汇总), 非空时为该受益人的个人汇总 (个人钱包展示)</p>
     *
     * @param purseType 钱包科目 (BALANCE / CCI)
     * @param accountId 受益账号ID, 空=全平台汇总
     * @return 待入账金额合计, 无记录返回 0
     */
    Money sumPendingCommission(PurseEnum.Type purseType, Long accountId);
}
