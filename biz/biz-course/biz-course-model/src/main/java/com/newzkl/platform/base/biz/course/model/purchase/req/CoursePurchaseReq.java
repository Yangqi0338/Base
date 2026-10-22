package com.newzkl.platform.base.biz.course.model.purchase.req;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 课程购买下单入参
 *
 * @author KC
 */
@Data
public class CoursePurchaseReq {

    /**
     * 课程ID
     */
    @NotNull
    private Long courseId;

    /**
     * 支付方式
     */
    @NotNull
    private PaymentEnum.PayType payType;

    /**
     * 用户ID
     */
    private Long userId;
}
