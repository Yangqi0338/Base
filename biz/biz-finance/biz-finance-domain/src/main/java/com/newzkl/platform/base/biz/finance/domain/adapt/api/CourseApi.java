package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

public interface CourseApi {
    void paySuccess(Long courseId, Long accountId, String courseNo, AccountEnum.Identity identity);
}
