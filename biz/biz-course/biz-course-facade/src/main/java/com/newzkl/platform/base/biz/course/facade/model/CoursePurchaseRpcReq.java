package com.newzkl.platform.base.biz.course.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 课程购买支付成功回调入参
 *
 * <p>支付域回调课程域时携带的课程与购买人信息, 用于写入课程拥有关系并递增购买数</p>
 *
 * @author KC
 */
@Data
public class CoursePurchaseRpcReq implements Serializable {

    /**
     * 课程ID
     */
    private Long courseId;

    /**
     * 购买人账号ID
     */
    private Long accountId;

    /**
     * 课程编号
     */
    private String courseNo;

    /**
     * 按课程与购买人构造回调入参
     *
     * @param courseId  课程ID
     * @param accountId 购买人账号ID
     * @param courseNo  课程编号
     * @return 课程购买支付成功回调入参
     */
    public static CoursePurchaseRpcReq of(Long courseId, Long accountId, String courseNo) {
        CoursePurchaseRpcReq req = new CoursePurchaseRpcReq();
        req.setCourseId(courseId);
        req.setAccountId(accountId);
        req.setCourseNo(courseNo);
        return req;
    }
}
