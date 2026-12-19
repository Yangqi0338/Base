package com.newzkl.platform.base.biz.finance.domain.adapt.spi;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;

import java.util.Collection;
import java.util.Map;

/**
 * 应用市场奖励发放计划查询 SPI
 *
 * <p>由 plugin-appmarket 实现, 财务域只通过该扩展点读取二期奖励计划聚合金额;
 * 仅支持余额账户与 CCI币账户对应的奖励类型</p>
 */
public interface AppMarketRewardPlanSpi {

    /**
     * 汇总待发放奖励计划金额
     *
     * <p>口径为 appmarket_reward_plan 中 status=PENDING_ISSUE、del_flag=0 的
     * installment_amount 合计, 平台级不按账号过滤</p>
     *
     * @param purseType 钱包科目 (BALANCE / CCI_COIN)
     * @return 待发放金额合计, 无记录返回 0
     */
    Money sumPendingInstallment(PurseEnum.Type purseType);

    /**
     * 按受益人账号汇总待发放奖励计划金额
     *
     * <p>口径为 appmarket_reward_plan 中 status=PENDING_ISSUE、del_flag=0 按
     * benefit_account_id 分组的 installment_amount 合计, 仅统计传入账号</p>
     *
     * @param purseType  钱包科目 (BALANCE / CCI_COIN)
     * @param accountIds 受益人账号集合
     * @return 账号ID → 待发放金额合计, 无记录返回空映射
     */
    Map<Long, Money> sumPendingInstallmentByAccounts(PurseEnum.Type purseType, Collection<Long> accountIds);

    /**
     * 按受益人账号汇总已发放奖励计划金额
     *
     * <p>口径为 appmarket_reward_plan 中 status=ISSUED、del_flag=0 按 benefit_account_id
     * 分组的 installment_amount 合计, 仅统计传入账号; 无记录账号不出现在结果中</p>
     *
     * @param purseType  钱包科目 (BALANCE / CCI_COIN)
     * @param accountIds 受益人账号集合
     * @return 账号ID → 已发放金额合计, 无记录返回空映射
     */
    Map<Long, Money> sumIssuedInstallmentByAccounts(PurseEnum.Type purseType, Collection<Long> accountIds);
}
