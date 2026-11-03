package com.newzkl.platform.base.biz.content.domain.service.impl;

import com.newzkl.platform.base.biz.content.domain.adapt.api.ChanmamaApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ChanmamaCacheRepository;
import com.newzkl.platform.base.biz.content.domain.config.ChanmamaProperties;
import com.newzkl.platform.base.biz.content.model.req.ChanmamaCalendarReq;
import com.newzkl.platform.base.biz.content.model.req.ChanmamaDayReq;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaDayDetailRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaDayTrendRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaHotspotRes;
import com.newzkl.platform.base.biz.content.model.res.ChanmamaTrendPointRes;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 蝉妈妈营销日历领域服务回归
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
class ChanmamaCalendarDomainImplTest {

    /**
     * 上游数据端口
     */
    @Mock
    private ChanmamaApi chanmamaApi;

    /**
     * 缓存仓储
     */
    @Mock
    private ChanmamaCacheRepository chanmamaCacheRepository;

    /**
     * 被测领域服务
     */
    @InjectMocks
    private ChanmamaCalendarDomainImpl chanmamaCalendarDomain;

    @Test
    void calendarReturnsCacheWithoutCallingUpstream() {
        ChanmamaCalendarReq req = calendarReq("2025-12-01", "2027-01-31");
        List<ChanmamaCalendarRes> cached = List.of(calendarItem());
        when(chanmamaCacheRepository.getCalendar("content:chanmama:calendar:2025-12-01:2027-01-31"))
                .thenReturn(cached);

        List<ChanmamaCalendarRes> result = chanmamaCalendarDomain.calendar(req);

        assertThat(result).isSameAs(cached);
        verifyNoInteractions(chanmamaApi);
    }

    @Test
    void calendarLoadsAndCachesWhenMiss() {
        ChanmamaCalendarReq req = calendarReq("2025-12-01", "2027-01-31");
        String key = "content:chanmama:calendar:2025-12-01:2027-01-31";
        List<ChanmamaCalendarRes> data = List.of(calendarItem());
        when(chanmamaCacheRepository.getCalendar(key)).thenReturn(null);
        when(chanmamaApi.marketingCalendar(req)).thenReturn(data);

        List<ChanmamaCalendarRes> result = chanmamaCalendarDomain.calendar(req);

        assertThat(result).isSameAs(data);
        verify(chanmamaCacheRepository).putCalendar(key, data, ChanmamaProperties.calendarTtlSeconds);
    }

    @Test
    void calendarRejectsOverlongRange() {
        ChanmamaCalendarReq req = calendarReq("2024-01-01", "2025-12-31");

        assertThatThrownBy(() -> chanmamaCalendarDomain.calendar(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("500");
        verifyNoInteractions(chanmamaApi);
    }

    @Test
    void dayDetailReturnsCacheWithoutCallingUpstream() {
        ChanmamaDayReq req = dayReq("2025-12-12", "双12", 3);
        ChanmamaDayDetailRes cached = detailRes();
        when(chanmamaCacheRepository.getDayDetail("content:chanmama:dayDetail:2025-12-12:3:双12"))
                .thenReturn(cached);

        ChanmamaDayDetailRes result = chanmamaCalendarDomain.dayDetail(req);

        assertThat(result).isSameAs(cached);
        verifyNoInteractions(chanmamaApi);
    }

    @Test
    void dayTrendLoadsAndCachesWhenMiss() {
        ChanmamaDayReq req = dayReq("2025-12-12", "双12", 3);
        String key = "content:chanmama:dayTrend:2025-12-12:3:双12";
        ChanmamaDayTrendRes data = trendRes();
        when(chanmamaCacheRepository.getDayTrend(key)).thenReturn(null);
        when(chanmamaApi.dayTrend(req)).thenReturn(data);

        ChanmamaDayTrendRes result = chanmamaCalendarDomain.dayTrend(req);

        assertThat(result).isSameAs(data);
        verify(chanmamaCacheRepository).putDayTrend(key, data, ChanmamaProperties.dayTtlSeconds);
    }

    @Test
    void dayDetailRejectsInvalidFestivalType() {
        ChanmamaDayReq req = dayReq("2025-12-12", "双12", 5);

        assertThatThrownBy(() -> chanmamaCalendarDomain.dayDetail(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("节点类型");
        verifyNoInteractions(chanmamaApi);
    }

    @Test
    void dayTrendRejectsInvalidDayFormat() {
        ChanmamaDayReq req = dayReq("2025/12/12", "双12", 3);

        assertThatThrownBy(() -> chanmamaCalendarDomain.dayTrend(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("yyyy-MM-dd");
        verifyNoInteractions(chanmamaApi);
    }

    /**
     * 构造日历查询入参
     *
     * @param start 开始日期
     * @param end   结束日期
     * @return 日历查询入参
     */
    private ChanmamaCalendarReq calendarReq(String start, String end) {
        ChanmamaCalendarReq req = new ChanmamaCalendarReq();
        req.setStartTime(start);
        req.setEndTime(end);
        return req;
    }

    /**
     * 构造单日查询入参
     *
     * @param day          节点日期
     * @param title        节点标题
     * @param festivalType 节点类型
     * @return 单日查询入参
     */
    private ChanmamaDayReq dayReq(String day, String title, int festivalType) {
        ChanmamaDayReq req = new ChanmamaDayReq();
        req.setDay(day);
        req.setTitle(title);
        req.setFestivalType(festivalType);
        return req;
    }

    /**
     * 构造日历节点
     *
     * @return 日历节点
     */
    private ChanmamaCalendarRes calendarItem() {
        ChanmamaCalendarRes res = new ChanmamaCalendarRes();
        res.setDay(1765468800L);
        res.setEndDay(1765900800L);
        res.setFestivalType(3);
        res.setRangeText("2025-12-01~2025-12-12");
        res.setShowSurgeTag(0);
        res.setTitle("双12");
        return res;
    }

    /**
     * 构造单日热点详情
     *
     * @return 热点详情
     */
    private ChanmamaDayDetailRes detailRes() {
        ChanmamaHotspotRes hotspot = new ChanmamaHotspotRes();
        hotspot.setTitle("双12冬日氛围感穿搭大赏");
        hotspot.setHotScore(8048032L);
        ChanmamaDayDetailRes res = new ChanmamaDayDetailRes();
        res.setHotspots(List.of(hotspot));
        res.setIsBi(0);
        res.setIsCy(0);
        return res;
    }

    /**
     * 构造单日趋势
     *
     * @return 趋势数据
     */
    private ChanmamaDayTrendRes trendRes() {
        ChanmamaTrendPointRes point = new ChanmamaTrendPointRes();
        point.setTimestamp(1766073600L);
        point.setAwemeCount(25890L);
        ChanmamaDayTrendRes res = new ChanmamaDayTrendRes();
        res.setTrends(List.of(point));
        res.setLastYearTrends(List.of(point));
        return res;
    }
}
