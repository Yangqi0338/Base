package com.newzkl.platform.base.biz.content.domain.service;

import com.newzkl.platform.base.biz.content.model.req.MarketingCalendarReq;
import com.newzkl.platform.base.biz.content.model.req.MarketingDayReq;
import com.newzkl.platform.base.biz.content.model.res.MarketingCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingDayDetailRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingDayTrendRes;

import java.util.List;

/**
 * 营销日历领域服务
 *
 * <p>负责参数校验、缓存键生成与缓存优先回源</p>
 *
 * @author KC
 */
public interface MarketingCalendarDomain {

    /**
     * 查询营销日历节点
     *
     * @param req 日期区间
     * @return 节点列表, 永不为 null
     */
    List<MarketingCalendarRes> calendar(MarketingCalendarReq req);

    /**
     * 查询单日热点详情
     *
     * @param req 节点日期、标题与类型
     * @return 热点详情
     */
    MarketingDayDetailRes dayDetail(MarketingDayReq req);

    /**
     * 查询单日营销热度趋势
     *
     * @param req 节点日期、标题与类型
     * @return 趋势数据
     */
    MarketingDayTrendRes dayTrend(MarketingDayReq req);
}
