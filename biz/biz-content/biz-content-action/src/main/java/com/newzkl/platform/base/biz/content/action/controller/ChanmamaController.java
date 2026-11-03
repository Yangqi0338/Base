package com.newzkl.platform.base.biz.content.action.controller;

import com.newzkl.platform.base.biz.content.domain.service.ChanmamaCalendarDomain;
import com.newzkl.platform.base.biz.content.model.req.ChanmamaCalendarReq;
import com.newzkl.platform.base.biz.content.model.req.ChanmamaDayReq;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaDayDetailRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaDayTrendRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 平台-蝉妈妈营销日历
 *
 * @author KC
 */
@RestController
@RequestMapping("/admin/content/chanmama")
@RequiredArgsConstructor
public class ChanmamaController {

    private final ChanmamaCalendarDomain chanmamaCalendarDomain;

    /**
     * 查询营销日历节点
     *
     * @param req 日期区间
     * @return 节点列表
     */
    @PostMapping("/calendar")
    public PlatformResult<List<ChanmamaCalendarRes>> calendar(@RequestBody ChanmamaCalendarReq req) {
        return PlatformResult.success(chanmamaCalendarDomain.calendar(req));
    }

    /**
     * 查询单日热点详情
     *
     * @param req 节点日期、标题与类型
     * @return 热点详情
     */
    @PostMapping("/day-detail")
    public PlatformResult<ChanmamaDayDetailRes> dayDetail(@RequestBody ChanmamaDayReq req) {
        return PlatformResult.success(chanmamaCalendarDomain.dayDetail(req));
    }

    /**
     * 查询单日营销热度趋势
     *
     * @param req 节点日期、标题与类型
     * @return 趋势数据
     */
    @PostMapping("/day-trend")
    public PlatformResult<ChanmamaDayTrendRes> dayTrend(@RequestBody ChanmamaDayReq req) {
        return PlatformResult.success(chanmamaCalendarDomain.dayTrend(req));
    }
}
