package com.newzkl.platform.base.biz.finance.model.purse.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

/**
 * @author niu
 * @description: 提现记录vo
 * @date 2023/12/27 15:28
 */
@Data
public class WithdrawRecordVO extends BaseRes {

    /**
     * 客户id
     */
    private Long accountId;

    /**
     * 客户名称
     */
    private String accountName;

    /**
     * 客户头像
     */
    private String accountHead;

    /**
     * 金额
     */
    private Money amount;

    /**
     * 配置
     */
    private WithdrawConfigVO config;

    /**
     * 提现时间
     */
    private String finishTime;

    /**
     * 三方交易单号
     */
    private String tripartiteTradeNo;

    /**
     * 状态
     */
    private AuditEnum.WithdrawSate state;

}
