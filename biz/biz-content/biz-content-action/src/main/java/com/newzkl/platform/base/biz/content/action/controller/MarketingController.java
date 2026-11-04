package com.newzkl.platform.base.biz.content.action.controller;

import com.newzkl.platform.base.biz.content.domain.service.MarketingCalendarDomain;
import com.newzkl.platform.base.biz.content.model.query.MarketingCalendarQuery;
import com.newzkl.platform.base.biz.content.model.res.MarketingCalendarOverviewRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 平台-营销日历
 *
 * @author KC
 */
@RestController
@RequestMapping("/admin/content/marketing")
@RequiredArgsConstructor
public class MarketingController {

    private final MarketingCalendarDomain marketingCalendarDomain;

    /**
     * 查询营销日历聚合数据
     *
     * @param query 节点类型与标题筛选
     * @return 关注类型与日历列表
     */
    @PostMapping("/calendar")
    public PlatformResult<MarketingCalendarOverviewRes> calendar(@RequestBody MarketingCalendarQuery query) {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "当前账号未登录");
        }
        return PlatformResult.success(marketingCalendarDomain.overview(query, accountId));
    }
}
