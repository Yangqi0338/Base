package com.newzkl.platform.base.biz.finance.model.purse.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 平台钱包用户列表行出参
 *
 * <p>平台端余额账户/CCI 账户 tab 的用户明细行: 累计结算金额=该用户已入账 (ENTERED)
 * 分佣合计, 可提现金额=该科目账户余额</p>
 *
 * @author noah
 */
@Data
public class PlatformPurseUserVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用户ID
     * @ext account_purse 账户归属账号
     */
    private Long accountId;

    /**
     * 用户昵称
     * @ext 跨域取账号资料, 账号不存在时为 null
     */
    private String nickname;

    /**
     * 用户头像
     * @ext 跨域取账号资料, 账号不存在时为 null
     */
    private String head;

    /**
     * 累计结算金额
     * @ext 分佣记录 state=已入账 (ENTERED) 的金额合计: 余额科目 sum balance_amount,
     * CCI 科目 sum cci_amount; 无已入账分佣为 0
     */
    private Money settledAmount;

    /**
     * 可提现金额
     * @ext account_purse 该科目行 amount (CCI 科目不可提现, 出口径与余额一致供列表展示)
     */
    private Money balanceAmount;
}
