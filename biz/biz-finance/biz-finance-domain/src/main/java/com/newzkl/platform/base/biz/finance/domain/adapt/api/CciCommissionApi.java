package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;

import java.util.List;
import java.util.Map;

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

    /**
     * 按受益账号分组汇总已入账 (ENTERED) 分佣金额
     *
     * <p>钱包「平台钱包用户列表」累计结算金额口径: 余额科目 sum balance_amount,
     * CCI 科目 sum cci_amount, 均按受益账号分组;
     * 无已入账记录的账号不在结果中, 调用方按缺省 0 处理</p>
     *
     * @param purseType 钱包科目 (BALANCE / CCI)
     * @param accountIds 受益账号ID集, 空集合返回空映射
     * @return 账号ID → 已入账分佣合计, 无已入账记录返回空映射
     */
    Map<Long, Money> listEnteredCommission(PurseEnum.Type purseType, List<Long> accountIds);
}
