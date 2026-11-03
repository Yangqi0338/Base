package com.newzkl.platform.base.biz.content.domain.adapt.api;

import com.newzkl.platform.base.biz.content.model.req.ChanmamaCalendarReq;
import com.newzkl.platform.base.biz.content.model.req.ChanmamaDayReq;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaDayDetailRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaDayTrendRes;

import java.util.List;

/**
 * 蝉妈妈数据源出站端口
 *
 * <p>只描述数据语义, 不暴露 HTTP 细节, 生产可替换为官方 API 实现</p>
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
    List<ChanmamaCalendarRes> marketingCalendar(ChanmamaCalendarReq req);

    /**
     * 查询单日热点详情
     *
     * @param req 节点日期、标题与类型
     * @return 热点详情
     */
    ChanmamaDayDetailRes dayDetail(ChanmamaDayReq req);

    /**
     * 查询单日营销热度趋势
     *
     * @param req 节点日期、标题与类型
     * @return 本期与去年同期趋势
     */
    ChanmamaDayTrendRes dayTrend(ChanmamaDayReq req);
}
