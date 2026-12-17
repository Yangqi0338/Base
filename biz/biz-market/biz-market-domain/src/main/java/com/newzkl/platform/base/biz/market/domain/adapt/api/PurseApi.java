package com.newzkl.platform.base.biz.market.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;

/**
 * 钱包跨服务出站端口 (outbound port)
 *
 * <p>分佣奖励入账走 biz-finance 通用动账链路, 本端口只收发裸参, 幂等由钱包侧按 bizNo+类型兜底</p>
 *
 * @author noah
 */
public interface PurseApi {

    /**
     * 钱包收益入账
     *
     * @param bizNo     业务单号 (分佣记录编号, 幂等键)
     * @param accountId 受益账号ID
     * @param purseType 钱包科目
     * @param alterType 动账类型
     * @param amount    入账金额
     */
    void purseAdd(String bizNo, Long accountId, PurseEnum.Type purseType, PurseEnum.AlterType alterType, Money amount);
}
