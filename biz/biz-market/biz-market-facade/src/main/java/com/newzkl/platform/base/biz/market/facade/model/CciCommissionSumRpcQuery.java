package com.newzkl.platform.base.biz.market.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * CCI 分佣待入账金额汇总入参
 *
 * <p>钱包服务「待入账金额」查询口径: 待入账 (WAIT_ENTRY) 分佣记录的金额合计;
 * accountId 为空时为全平台汇总 (平台钱包汇总), 非空时为按受益人的个人汇总 (个人钱包展示)</p>
 *
 * @author noah
 */
@Data
public class CciCommissionSumRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 钱包科目编码
     * @ext PurseEnum.Type 的 code, 仅开放 BALANCE(15) 与 CCI(14), 其余拒绝
     */
    private Integer purseType;

    /**
     * 受益账号ID
     * @ext 分佣记录 benefit_account_id, 空=全平台汇总, 非空=按受益人过滤
     */
    private Long accountId;

    /**
     * 构建汇总查询
     *
     * @param purseType 钱包科目编码
     * @param accountId 受益账号ID, 空=全平台汇总
     * @return 汇总查询
     */
    public static CciCommissionSumRpcQuery of(Integer purseType, Long accountId) {
        CciCommissionSumRpcQuery query = new CciCommissionSumRpcQuery();
        query.setPurseType(purseType);
        query.setAccountId(accountId);
        return query;
    }
}
