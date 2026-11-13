package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 钱包限时充值入参
 *
 * <p>支持限时金额充值场景(套餐赠送额度等), 通过 {@code expireTime} 指定过期时间</p>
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
     * 钱包科目
     */
    private PurseEnum.Type purseType;

    /**
     * 充值金额
     */
    private Money amount;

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

    /**
     * 过期时间
     * <p>null = 永久有效</p>
     */
    private LocalDateTime expireTime;
}
