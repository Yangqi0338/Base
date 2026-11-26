package com.newzkl.platform.base.biz.finance.model.purse.req;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 会员钱包转赠请求
 *
 * <p>分销中心会员钱包转赠入口, 转出方取当前登录会员, 仅限余额/CCI 科目, 不涉及现金以外的科目</p>
 *
 * @author noah
 */
@Data
public class PurseTransferReq {

    /**
     * 转赠钱包科目
     *
     * @ext 仅放行 CCI / BALANCE, 其余科目后端参数拒绝
     */
    @NotNull
    private PurseEnum.Type purseType;

    /**
     * 转赠目标会员账号ID
     */
    @NotNull
    private Long targetAccountId;

    /**
     * 转赠金额 (分)
     */
    @NotNull
    private Money amount;

    /**
     * 幂等键
     *
     * <p>前端生成的转赠操作单号, 同一转赠意图重复提交落同键, 后端查重跳过</p>
     */
    @NotNull
    private String bizNo;
}
