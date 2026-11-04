package com.newzkl.platform.base.biz.content.domain.adapt.api;

import com.newzkl.platform.base.biz.content.model.req.MarketingCalendarReq;
import com.newzkl.platform.base.biz.content.model.req.MarketingDayReq;
import com.newzkl.platform.base.biz.content.model.res.MarketingCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingDayDetailRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingDayTrendRes;

import java.util.List;

/**
 * 蝉妈妈数据源出站端口
 *
 * <p>只描述蝉妈妈数据语义, 不暴露 HTTP 与缓存细节</p>
 *
 * @author KC
 */
public interface ChanmamaApi {

    /**
     * 查询营销日历节点
     *
     * @param req 日期区间
     * @return 节点列表, 永不为 null
     */
    List<MarketingCalendarRes> marketingCalendar(MarketingCalendarReq req);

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
     * @return 本期与去年同期趋势
     */
    MarketingDayTrendRes dayTrend(MarketingDayReq req);
}
