package com.newzkl.platform.base.biz.order.action.cmd;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;


/**
 * @author muc_fang
 * @Description:
 * @date 2023/12/816:38
 */
public class RefundCmd {
    @Data
    public static class Audit{
        /**
         * 售后单id
         */
        private Long refundId;

        /**
         * 交易单号  和 售后单id二选一
         */
        private String orderNo;
        /**
         * 审核操作
         * 0 拒绝 1 通过
         */
        @NotNull
        private CommonEnum.YesOrNo execute;
        private String reason;
    }
    @Data
    public static class PlatformExecute {
        /**
         * 售后单id
         */
        @NotNull
        private Long refundId;
        /**
         * 裁决结果
         *
         * @ext 0 渠道商原因(驳回) 1 供应商原因(通过退款)
         */
        @NotNull
        private Integer execute;
        /**
         * 裁决说明
         *
         * @ext 驳回时必填, 落 refund_ext.platformReason/refuseReason
         */
        private String reason;
    }
}
