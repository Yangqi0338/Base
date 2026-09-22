package com.newzkl.platform.base.biz.finance.model.pay.res;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 课程订单信息 (存入 Payment.orderInfo JSON)
 *
 * @author KC
 */
@Data
public class CourseOrderInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 课程编号
     */
    private String courseNum;

    /**
     * 课程标题
     */
    private String courseTitle;

    /**
     * 购买用户ID
     */
    private Long userId;

    /**
     * 课程原价(分)
     */
    private Long originalPrice;

    /**
     * 订单过期时间
     */
    private LocalDateTime expireTime;

    /**
     * 订单取消时间
     */
    private LocalDateTime cancelTime;

    /**
     * 备注
     */
    private String remark;
}
