package com.newzkl.platform.base.biz.market.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * CCI 分佣待入账金额汇总入参
 *
 * <p>平台钱包汇总「待入账金额」查询口径: 全部用户待入账 (WAIT_ENTRY) 分佣记录的金额合计</p>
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
     * 构建汇总查询
     *
     * @param purseType 钱包科目编码
     * @return 汇总查询
     */
    public static CciCommissionSumRpcQuery of(Integer purseType) {
        CciCommissionSumRpcQuery query = new CciCommissionSumRpcQuery();
        query.setPurseType(purseType);
        return query;
    }
}
