package com.newzkl.platform.base.biz.market.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * CCI 分佣已入账金额按账号分组汇总入参
 *
 * <p>钱包服务「平台钱包用户列表」查询口径: 已入账 (ENTERED) 分佣记录按受益账号分组的金额合计;
 * 平台钱包用户列表按账户分页后, 携带本页账号集批量取每个用户的累计结算金额</p>
 *
 * @author noah
 */
@Data
public class CciCommissionEnteredRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 钱包科目编码
     * @ext PurseEnum.Type 的 code, 仅开放 BALANCE(15) 与 CCI(14), 其余拒绝
     */
    private Integer purseType;

    /**
     * 受益账号ID集
     * @ext 分佣记录 benefit_account_id, 空集合返回空结果 (调用方按页批量携带)
     */
    private List<Long> accountIdList;

    /**
     * 构建分组汇总查询
     *
     * @param purseType 钱包科目编码
     * @param accountIdList 受益账号ID集
     * @return 分组汇总查询
     */
    public static CciCommissionEnteredRpcQuery of(Integer purseType, List<Long> accountIdList) {
        CciCommissionEnteredRpcQuery query = new CciCommissionEnteredRpcQuery();
        query.setPurseType(purseType);
        query.setAccountIdList(accountIdList);
        return query;
    }
}
