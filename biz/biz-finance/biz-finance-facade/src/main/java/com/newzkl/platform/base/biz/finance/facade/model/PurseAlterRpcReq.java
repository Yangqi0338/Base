package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 钱包通用动账入参
 *
 * <p>跨域调用方按账户+身份+科目发起一次动账, 不自带业务语义; 出账与返还由调用端点区分</p>
 */
@Data
public class PurseAlterRpcReq implements Serializable {

    /**
     * 账户 ID
     */
    private Long accountId;

    /**
     * 账户身份
     * @ext 决定落库的客户类型(PurseEnum.User)
     */
    private AccountEnum.Identity identity;

    /**
     * 钱包科目
     */
    private PurseEnum.Type purseType;

    /**
     * 变动金额
     * @ext 出账为扣减额, 返还为退还额
     */
    private Money amount;

    /**
     * 动账语义类型
     * @ext 记入变动记录, 决定展示文案
     */
    private PurseEnum.AlterType alterType;

    /**
     * 业务单号
     * @ext 记入变动记录的关联键, 供对账与幂等追溯
     */
    private String bizNo;

    /**
     * 备注
     */
    private String remark;
}
