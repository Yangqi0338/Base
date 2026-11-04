package com.newzkl.platform.base.biz.content.domain.service.impl;

import com.newzkl.platform.base.biz.content.domain.adapt.api.ChanmamaApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MarketingCalendarRepository;
import com.newzkl.platform.base.biz.content.domain.config.MarketingProperties;
import com.newzkl.platform.base.biz.content.model.dto.MarketingChanmamaCalendarDTO;
import com.newzkl.platform.base.biz.content.model.dto.MarketingTrendDTO;
import com.newzkl.platform.base.biz.content.model.query.MarketingCalendarQuery;
import com.newzkl.platform.base.biz.content.model.req.MarketingCalendarReq;
import com.newzkl.platform.base.biz.content.model.res.MarketingCalendarOverviewRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingHotspotInfo;
import com.newzkl.platform.base.biz.content.model.res.MarketingTrendPointInfo;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.model.enums.content.MarketingEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
     * 上游数据端口
     */
    @Mock
    private ChanmamaApi chanmamaApi;

    /**
     * 营销日历仓储
     */
    @Mock
    private MarketingCalendarRepository marketingCalendarRepository;

    /**
     * 被测领域服务
     */
    @InjectMocks
    private MarketingCalendarDomainImpl marketingCalendarDomain;

    @BeforeEach
    void setUp() {
        MarketingProperties.syncSleepMillis = 0;
    }

    @Test
    void overviewWithoutPreferenceReturnsAllTypes() {
        MarketingCalendarQuery query = new MarketingCalendarQuery();
        when(marketingCalendarRepository.getFestivalTypes(1L)).thenReturn(Set.of());
        when(marketingCalendarRepository.list(any(), any(), anyList(), any()))
                .thenReturn(List.of(calendarDto()));

        MarketingCalendarOverviewRes result = marketingCalendarDomain.overview(query, 1L);

        assertThat(result.getFestivalTypes()).containsExactly(MarketingEnum.FestivalType.values());
        assertThat(result.getList()).hasSize(1);
        assertThat(result.getList().get(0).getDayDetail()).hasSize(1);
        verifyNoInteractions(chanmamaApi);
    }

    @Test
    void overviewWithRequestTypesOverwritesPreference() {
        MarketingCalendarQuery query = new MarketingCalendarQuery();
        query.setFestivalTypes(List.of(MarketingEnum.FestivalType.ACTIVITY,
                MarketingEnum.FestivalType.FESTIVAL));
        when(marketingCalendarRepository.list(any(), any(), anyList(), any()))
                .thenReturn(List.of(calendarDto()));

        MarketingCalendarOverviewRes result = marketingCalendarDomain.overview(query, 1L);

        verify(marketingCalendarRepository).replaceFestivalTypes(eq(1L), eq(query.getFestivalTypes()));
        assertThat(result.getFestivalTypes()).containsExactly(
                MarketingEnum.FestivalType.ACTIVITY, MarketingEnum.FestivalType.FESTIVAL);
        verifyNoInteractions(chanmamaApi);
    }

    @Test
    void overviewUsesStoredPreferenceWhenRequestEmpty() {
        MarketingCalendarQuery query = new MarketingCalendarQuery();
        when(marketingCalendarRepository.getFestivalTypes(1L))
                .thenReturn(Set.of(MarketingEnum.FestivalType.SOLAR_TERM));
        when(marketingCalendarRepository.list(any(), any(), anyList(), any()))
                .thenReturn(List.of(calendarDto()));

        MarketingCalendarOverviewRes result = marketingCalendarDomain.overview(query, 1L);

        assertThat(result.getFestivalTypes()).containsExactly(MarketingEnum.FestivalType.SOLAR_TERM);
        verify(marketingCalendarRepository, never()).replaceFestivalTypes(any(), any());
        verifyNoInteractions(chanmamaApi);
    }

    @Test
    void overviewRejectsNullAccount() {
        assertThatThrownBy(() -> marketingCalendarDomain.overview(new MarketingCalendarQuery(), null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("账号");
    }

    @Test
    void syncInsertsMissingCalendarAndFetchesDetail() {
        LocalDate day = LocalDate.now().plusDays(1);
        MarketingCalendarRes item = calendarRes(day, MarketingEnum.FestivalType.ACTIVITY, "双12");
        when(chanmamaApi.marketingCalendar(any(MarketingCalendarReq.class))).thenReturn(List.of(item));
        when(marketingCalendarRepository.findByKey(day, MarketingEnum.FestivalType.ACTIVITY, "双12"))
                .thenReturn(null);
        when(chanmamaApi.dayDetail(any())).thenReturn(hotspots());
        when(chanmamaApi.dayTrend(any())).thenReturn(trend());

        marketingCalendarDomain.sync();

        verify(marketingCalendarRepository).insert(any(MarketingChanmamaCalendarDTO.class));
        verify(chanmamaApi).dayDetail(any());
        verify(chanmamaApi).dayTrend(any());
    }

    @Test
    void syncSkipsDetailWhenTodayDataExists() {
        LocalDate day = LocalDate.now();
        MarketingCalendarRes item = calendarRes(day, MarketingEnum.FestivalType.ACTIVITY, "双12");
        MarketingChanmamaCalendarDTO existing = calendarDto();
        existing.setId(10L);
        existing.setUpdateTime(LocalDateTime.now());
        when(chanmamaApi.marketingCalendar(any(MarketingCalendarReq.class))).thenReturn(List.of(item));
        when(marketingCalendarRepository.findByKey(day, MarketingEnum.FestivalType.ACTIVITY, "双12"))
                .thenReturn(existing);

        marketingCalendarDomain.sync();

        verify(chanmamaApi, never()).dayDetail(any());
        verify(chanmamaApi, never()).dayTrend(any());
        verify(marketingCalendarRepository).update(existing);
    }

    /**
     * 构造日历出参
     *
     * @param day          日期
     * @param festivalType 类型
     * @param title        标题
     * @return 日历出参
     */
    private MarketingCalendarRes calendarRes(LocalDate day, MarketingEnum.FestivalType festivalType,
                                             String title) {
        MarketingCalendarRes res = new MarketingCalendarRes();
        res.setDay(day);
        res.setEndDay(day);
        res.setFestivalType(festivalType);
        res.setRangeText("");
        res.setSurge(CommonEnum.YesOrNo.NO);
        res.setTitle(title);
        return res;
    }

    /**
     * 构造内部数据
     *
     * @return 内部数据
     */
    private MarketingChanmamaCalendarDTO calendarDto() {
        MarketingChanmamaCalendarDTO dto = new MarketingChanmamaCalendarDTO();
        dto.setDay(LocalDate.now());
        dto.setEndDay(LocalDate.now());
        dto.setFestivalType(MarketingEnum.FestivalType.ACTIVITY);
        dto.setRangeText("");
        dto.setSurge(CommonEnum.YesOrNo.NO);
        dto.setTitle("双12");
        dto.setDayDetail(hotspots());
        dto.setDayTrend(trend().getTrends());
        dto.setLastYearTrends(trend().getLastYearTrends());
        return dto;
    }

    /**
     * 构造热点列表
     *
     * @return 热点列表
     */
    private List<MarketingHotspotInfo> hotspots() {
        MarketingHotspotInfo hotspot = new MarketingHotspotInfo();
        hotspot.setTitle("双12");
        return List.of(hotspot);
    }

    /**
     * 构造趋势
     *
     * @return 趋势
     */
    private MarketingTrendDTO trend() {
        MarketingTrendPointInfo point = new MarketingTrendPointInfo();
        point.setDate(LocalDate.now());
        point.setAwemeCount(1L);
        MarketingTrendDTO dto = new MarketingTrendDTO();
        dto.setTrends(List.of(point));
        dto.setLastYearTrends(List.of(point));
        return dto;
    }
}
