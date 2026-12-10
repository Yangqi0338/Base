package com.newzkl.platform.base.biz.tenant.action.cmd;

import com.newzkl.platform.base.common.core.model.money.Money;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 租户命令集
 *
 * @author KC
 */
public class TenantCmd {

    /**
     * 充值采购金请求
     */
    @Data
    public static class RechargeReq {
        @NotNull(message = "渠道账号ID不能为空")
        private Long id;


        @Positive
        @NotNull(message = "充值金额不能为空")
        private Money amount;
    }

    /**
     * 扣减采购金请求
     */
    @Data
    public static class DeductReq {
        @NotNull(message = "渠道账号ID不能为空")
        private Long id;

        @Positive
        @NotNull(message = "扣减金额不能为空")
        private Money amount;

        private String description;
    }
}
