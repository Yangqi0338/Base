package com.newzkl.platform.base.biz.course.application.provider;

import com.newzkl.platform.base.biz.course.domain.service.CourseDomain;
import com.newzkl.platform.base.biz.course.facade.CoursePurchaseFacade;
import com.newzkl.platform.base.biz.course.facade.model.CoursePurchaseRpcReq;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 课程购买回调实现
 *
 * <p>消费方 = biz-finance 支付回调, 写入课程-用户拥有关系。</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class CoursePurchaseFacadeImpl implements CoursePurchaseFacade {

    private final CourseDomain courseDomain;

    @Override
    public void paySuccess(CoursePurchaseRpcReq req) {
        Long courseId = req.getCourseId();
        Long accountId = req.getAccountId();
        String courseNo = req.getCourseNo();
        courseDomain.paySuccess(courseId, accountId, courseNo);
    }
}
