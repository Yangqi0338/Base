package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 全量支付记录分页查询
 */
@Data
public class PaymentRecordRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 消费类型
     */
    private EarningsEnum.ConsumeType consumeType;

    /**
     * 订单号
     */
    private String orderNo;

    /**
     * 支付状态
     */
    private PaymentEnum.PayState payState;

    /**
     * 支付开始时间
     */
    private LocalDateTime payTimeStart;

    /**
     * 支付结束时间
     */
    private LocalDateTime payTimeEnd;

    /**
     * 当前页
     */
    private Integer pageNo;

    /**
     * 每页数量
     */
    private Integer pageSize;
}
