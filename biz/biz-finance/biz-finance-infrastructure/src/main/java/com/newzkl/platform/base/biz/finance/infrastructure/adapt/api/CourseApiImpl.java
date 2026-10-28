package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.course.facade.CoursePurchaseFacade;
import com.newzkl.platform.base.biz.course.facade.model.CoursePurchaseRpcReq;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.CourseApi;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Service;

@Service
public class CourseApiImpl implements CourseApi {

    @RpcReference
    private CoursePurchaseFacade coursePurchaseFacade;

    @Override
    public void paySuccess(Long courseId, Long accountId, String courseNo, AccountEnum.Identity identity) {
        coursePurchaseFacade.paySuccess(CoursePurchaseRpcReq.of(courseId, accountId, courseNo, identity));
    }
}
