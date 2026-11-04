package com.newzkl.platform.base.biz.content.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.content.infrastructure.gateway.ChanmamaGateway;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaCalendarItemDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaDayDetailDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaDayTrendDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaHotspotDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaTrendPointDTO;
import com.newzkl.platform.base.biz.content.model.res.MarketingCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingDayDetailRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingDayTrendRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MarketingEnum;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * 蝉妈妈出参转项目格式回归
 *
 * @author KC
 */
class ChanmamaApiImplConversionTest {

    /**
     * 被测端口实现
     */
    private final ChanmamaApiImpl chanmamaApi = new ChanmamaApiImpl(mock(ChanmamaGateway.class));

    @Test
    void convertsCalendarToProjectRes() {
        ChanmamaCalendarItemDTO dto = new ChanmamaCalendarItemDTO();
        dto.setDay(1765036800L);
        dto.setEndDay(1765036800L);
        dto.setFestivalType(2);
        dto.setRangeText("");
        dto.setShowSurgeTag(0);
        dto.setTitle("大雪");

        List<MarketingCalendarRes> result = chanmamaApi.toCalendarRes(List.of(dto));

        assertThat(result).hasSize(1);
        MarketingCalendarRes res = result.get(0);
        assertThat(res.getDay()).isEqualTo("2025-12-07");
        assertThat(res.getEndDay()).isEqualTo("2025-12-07");
        assertThat(res.getFestivalType()).isEqualTo(MarketingEnum.FestivalType.SOLAR_TERM);
        assertThat(res.getFestivalTypeDesc()).isEqualTo("节气");
        assertThat(res.getSurge()).isEqualTo(CommonEnum.YesOrNo.NO);
        assertThat(res.getTitle()).isEqualTo("大雪");
    }

    @Test
    void convertsHotspotAndDropsInternalFields() {
        ChanmamaHotspotDTO dto = new ChanmamaHotspotDTO();
        dto.setTitle("双12冬日氛围感穿搭大赏");
        dto.setHotScore(8048032L);
        dto.setIndex(2);
        dto.setIsAiRecommend(1);
        dto.setIsHot(0);
        dto.setIsLastYearHotspot(0);
        dto.setIsNew(1);
        ChanmamaDayDetailDTO detail = new ChanmamaDayDetailDTO();
        detail.setHotspots(List.of(dto));
        detail.setIsBi(1);
        detail.setIsCy(0);
        detail.setIsEncrypt(false);

        MarketingDayDetailRes result = chanmamaApi.toDayDetailRes(detail);

        assertThat(result.getHotspots()).hasSize(1);
        assertThat(result.getHotspots().get(0).getTitle()).isEqualTo("双12冬日氛围感穿搭大赏");
        assertThat(result.getHotspots().get(0).getHotScore()).isEqualTo(8048032L);
        assertThat(result.getHotspots().get(0).getRecommend()).isEqualTo(CommonEnum.YesOrNo.YES);
        assertThat(result.getHotspots().get(0).getPlatformHot()).isEqualTo(CommonEnum.YesOrNo.NO);
        assertThat(result.getHotspots().get(0).getNewHot()).isEqualTo(CommonEnum.YesOrNo.YES);
    }

    @Test
    void convertsTrendDates() {
        ChanmamaTrendPointDTO dto = new ChanmamaTrendPointDTO();
        dto.setTimestamp(1766073600L);
        dto.setAwemeCount(25890L);
        ChanmamaDayTrendDTO trend = new ChanmamaDayTrendDTO();
        trend.setTrends(List.of(dto));
        trend.setLastYearTrends(List.of(dto));

        MarketingDayTrendRes result = chanmamaApi.toDayTrendRes(trend);

        assertThat(result.getTrends()).hasSize(1);
        assertThat(result.getTrends().get(0).getDate()).matches("\\d{4}-\\d{2}-\\d{2}");
        assertThat(result.getTrends().get(0).getAwemeCount()).isEqualTo(25890L);
        assertThat(result.getLastYearTrends()).hasSize(1);
    }
}
