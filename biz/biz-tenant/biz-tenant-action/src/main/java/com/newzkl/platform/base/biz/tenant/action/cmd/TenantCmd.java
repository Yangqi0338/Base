package com.newzkl.platform.base.biz.tenant.action.cmd;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 租户命令集合
 *
 * @author KC
 */
public class TenantCmd {

    /**
     * 充值采购金命令
     */
    @Data
    public static class RechargeReq {
        @NotNull(message = "租户ID不能为空")
        private Long id;

        @Positive(message = "充值金额必须大于0")
        private long amount;
    }

    /**
     * 扣减采购金命令
     */
    @Data
    public static class DeductReq {
        @NotNull(message = "租户ID不能为空")
        private Long id;

        @Positive(message = "扣减金额必须大于0")
        private long amount;

        private String description;
    }
}
