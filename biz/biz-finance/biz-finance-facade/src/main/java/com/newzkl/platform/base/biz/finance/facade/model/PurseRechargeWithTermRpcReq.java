package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 钱包限时充值入参
 *
 * <p>支持真实余额 + 限时赠送余额同时充值，用于套餐购买等场景</p>
 *
 * @author KC
 */
@Data
public class PurseRechargeWithTermRpcReq implements Serializable {

    /**
     * 账户 ID
     */
    private Long accountId;

    /**
     * 账户身份
     */
    private AccountEnum.Identity identity;

    /**
     * 真实充值金额 (永久有效)
     */
    private Money amount;

    /**
     * 限时赠送金额列表
     * <p>null 或空列表 = 无赠送额度</p>
     */
    private List<TermAmountRpcVO> termAmounts;

    /**
     * 动账语义类型
     */
    private PurseEnum.AlterType alterType;

    /**
     * 业务单号
     */
    private String bizNo;

    /**
     * 备注
     */
    private String remark;
}
