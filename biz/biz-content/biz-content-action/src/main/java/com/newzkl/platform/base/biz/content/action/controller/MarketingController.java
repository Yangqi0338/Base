package com.newzkl.platform.base.biz.content.action.controller;

import com.newzkl.platform.base.biz.content.domain.service.MarketingCalendarDomain;
import com.newzkl.platform.base.biz.content.model.req.MarketingCalendarReq;
import com.newzkl.platform.base.biz.content.model.req.MarketingDayReq;
import com.newzkl.platform.base.biz.content.model.res.MarketingCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingDayDetailRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingDayTrendRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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
     * 查询营销日历节点
     *
     * @param req 日期区间
     * @return 节点列表
     */
    @PostMapping("/calendar")
    public PlatformResult<List<MarketingCalendarRes>> calendar(@RequestBody MarketingCalendarReq req) {
        return PlatformResult.success(marketingCalendarDomain.calendar(req));
    }

    /**
     * 查询单日热点详情
     *
     * @param req 节点日期、标题与类型
     * @return 热点详情
     */
    @PostMapping("/day-detail")
    public PlatformResult<MarketingDayDetailRes> dayDetail(@RequestBody MarketingDayReq req) {
        return PlatformResult.success(marketingCalendarDomain.dayDetail(req));
    }

    /**
     * 查询单日营销热度趋势
     *
     * @param req 节点日期、标题与类型
     * @return 趋势数据
     */
    @PostMapping("/day-trend")
    public PlatformResult<MarketingDayTrendRes> dayTrend(@RequestBody MarketingDayReq req) {
        return PlatformResult.success(marketingCalendarDomain.dayTrend(req));
    }
}
