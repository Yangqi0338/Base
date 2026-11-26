package com.newzkl.platform.base.biz.finance.model.purse.req;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 会员钱包平台充值请求
 *
 * <p>管理端给指定会员的余额/CCI 科目直接入账, 无审核; 充入余额计入可提现累计</p>
 *
 * @author noah
 */
@Data
public class MemberPurseRechargeReq {

    /**
     * 充值目标会员账号ID
     */
    @NotNull
    private Long targetAccountId;

    /**
     * 充值钱包科目
     *
     * <p>仅支持余额(BALANCE)/CCI(CCI) 两科目</p>
     */
    @NotNull
    private PurseEnum.Type purseType;

    /**
     * 充值金额 (元)
     *
     * <p>出入参均以元为单位 (字符串/数字均可, 如 {@code "1000"} 表示 1000 元);
     * 内部存储按分换算, 前端勿传分</p>
     */
    @NotNull
    private Money amount;

    /**
     * 幂等键
     *
     * <p>前端生成的充值操作单号, 同一充值意图重复提交落同键, 后端查重跳过</p>
     */
    @NotNull
    private String bizNo;

    /**
     * 入账备注
     */
    private String remark;
}
