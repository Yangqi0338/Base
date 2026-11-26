package com.newzkl.platform.base.biz.finance.model.purse.req;

import com.newzkl.platform.base.common.core.model.money.Money;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * CCI 账户转赠请求
 *
 * <p>分销中心 CCI 账户转赠入口, 转出方取当前登录会员, 仅限 CCI 科目, 不涉及现金科目</p>
 *
 * @author noah
 */
@Data
public class CciTransferReq {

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
