package com.newzkl.platform.base.biz.course.application.service;

import com.newzkl.platform.base.biz.course.model.purchase.req.CoursePurchaseReq;
import com.newzkl.platform.base.biz.course.model.purchase.res.CoursePurchaseCreateRes;

/**
 * 课程应用服务
 *
 * @author KC
 */
public interface CourseService {

    /**
     * 课程购买下单
     *
     * <p>先检查是否已购买, 再调用 finance Payment 发起支付。
     * 售价为 0 直接置支付成功并写入拥有关系, 否则返回支付二维码。</p>
     *
     * @param req 购买入参(userId 由登录态覆写)
     * @return 下单出参(含支付二维码)
     */
    CoursePurchaseCreateRes createCoursePurchaseRecord(CoursePurchaseReq req);
}
