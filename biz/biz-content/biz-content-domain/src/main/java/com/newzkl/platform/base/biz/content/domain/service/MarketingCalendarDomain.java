package com.newzkl.platform.base.biz.content.domain.service;

import com.newzkl.platform.base.biz.content.model.query.MarketingCalendarQuery;
import com.newzkl.platform.base.biz.content.model.res.MarketingCalendarOverviewRes;

/**
 * 营销日历领域服务
 *
 * <p>负责聚合查询、关注类型与每日同步</p>
 *
 * @author KC
 */
public interface MarketingCalendarDomain {

    /**
     * 查询营销日历聚合数据
     *
     * @param query     筛选条件
     * @param accountId 当前账号 ID
     * @return 聚合数据
     */
    MarketingCalendarOverviewRes overview(MarketingCalendarQuery query, Long accountId);

    /**
     * 同步上游营销日历与单日明细
     */
    void sync();
}
