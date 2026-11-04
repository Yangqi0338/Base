package com.newzkl.platform.base.biz.content.domain.service.impl;

import com.newzkl.platform.base.biz.content.domain.adapt.api.ChanmamaApi;
import com.newzkl.platform.base.biz.content.model.req.MarketingCalendarReq;
import com.newzkl.platform.base.biz.content.model.req.MarketingDayReq;
import com.newzkl.platform.base.biz.content.model.res.MarketingCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingDayDetailRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingHotspotRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.content.MarketingEnum;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 营销日历领域服务回归
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
class MarketingCalendarDomainImplTest {

    /**
     * 蝉妈妈数据源端口
     */
    @Mock
    private ChanmamaApi chanmamaApi;

    /**
     * 被测领域服务
     */
    @InjectMocks
    private MarketingCalendarDomainImpl marketingCalendarDomain;

    @Test
    void calendarReturnsUpstreamData() {
        MarketingCalendarReq req = calendarReq("2025-12-01", "2027-01-31");
        List<MarketingCalendarRes> data = List.of(calendarItem());
        when(chanmamaApi.marketingCalendar(req)).thenReturn(data);

        List<MarketingCalendarRes> result = marketingCalendarDomain.calendar(req);

        assertThat(result).isSameAs(data);
    }

    @Test
    void calendarRejectsOverlongRange() {
        MarketingCalendarReq req = calendarReq("2024-01-01", "2025-12-31");

        assertThatThrownBy(() -> marketingCalendarDomain.calendar(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("500");
        verifyNoInteractions(chanmamaApi);
    }

    @Test
    void dayDetailReturnsUpstreamData() {
        MarketingDayReq req = dayReq("2025-12-12", "双12", 3);
        MarketingDayDetailRes data = detailRes();
        when(chanmamaApi.dayDetail(req)).thenReturn(data);

        MarketingDayDetailRes result = marketingCalendarDomain.dayDetail(req);

        assertThat(result).isSameAs(data);
    }

    @Test
    void dayDetailRejectsInvalidFestivalType() {
        MarketingDayReq req = dayReq("2025-12-12", "双12", 5);

        assertThatThrownBy(() -> marketingCalendarDomain.dayDetail(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("节点类型");
        verifyNoInteractions(chanmamaApi);
    }

    @Test
    void dayTrendRejectsInvalidDayFormat() {
        MarketingDayReq req = dayReq("2025/12/12", "双12", 3);

        assertThatThrownBy(() -> marketingCalendarDomain.dayTrend(req))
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
    private MarketingCalendarReq calendarReq(String start, String end) {
        MarketingCalendarReq req = new MarketingCalendarReq();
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
    private MarketingDayReq dayReq(String day, String title, int festivalType) {
        MarketingDayReq req = new MarketingDayReq();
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
    private MarketingCalendarRes calendarItem() {
        MarketingCalendarRes res = new MarketingCalendarRes();
        res.setDay("2025-12-12");
        res.setEndDay("2025-12-16");
        res.setFestivalType(MarketingEnum.FestivalType.ACTIVITY);
        res.setRangeText("2025-12-01~2025-12-12");
        res.setSurge(CommonEnum.YesOrNo.NO);
        res.setTitle("双12");
        return res;
    }

    /**
     * 构造单日热点详情
     *
     * @return 热点详情
     */
    private MarketingDayDetailRes detailRes() {
        MarketingHotspotRes hotspot = new MarketingHotspotRes();
        hotspot.setTitle("双12冬日氛围感穿搭大赏");
        hotspot.setHotScore(8048032L);
        MarketingDayDetailRes res = new MarketingDayDetailRes();
        res.setHotspots(List.of(hotspot));
        return res;
    }
}
