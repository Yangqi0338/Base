package com.newzkl.platform.base.biz.order.action.cmd;


import com.newzkl.platform.base.biz.order.model.req.MemberOrderCreateCommand;
import com.newzkl.platform.base.biz.order.model.req.OrderCreateCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serializable;

/**
 * @author muc_fang
 * @Description:
 * @date 2024/4/714:07
 */
public class OrderCmd {
    @Data
    public static class OrderCreate {
        /**
         * 下单参数
         */
        @Valid
        private OrderCreateCommand orderCreateCommand;
        /**
         * C端客户下单参数
         */
        @Valid
        private MemberOrderCreateCommand memberOrderCreateCommand;
    }
    @Data
    public static class SettleTypeList {
        /**
         * 结算单ID
         */
        @NotEmpty
        private Long settleRecordId;
        /**
         * 类型 0 商品 1 运费 2 售后冲正
         */
        @NotEmpty
        private Integer type;
    }

    /**
     * 物流轨迹查询入参 (自 biz-sys {@code SysCmd.DeliverQueryReq} 迁入)
     *
     * <p>字段名逐字沿用旧命名, 前端契约不变</p>
     *
     * @author KC
     */
    @Data
    public static class DeliverQueryReq implements Serializable {

        /**
         * 快递公司类型编码, 不传时由三方自动识别
         */
        private String type;

        /**
         * 快递单号
         */
        private String number;

        /**
         * 收件人手机号
         */
        private String mobile;
    }
}
