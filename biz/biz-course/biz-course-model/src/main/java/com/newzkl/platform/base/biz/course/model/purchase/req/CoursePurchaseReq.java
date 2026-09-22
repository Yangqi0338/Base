package com.newzkl.platform.base.biz.course.model.purchase.req;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 课程购买下单入参
 *
 * <p>迁移自 {@code com.zkl.scm.user.domain.course.model.req.CoursePurchaseReq}。
 * {@code jakarta.validation} 换 {@code jakarta.validation}, 语义不变。</p>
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
