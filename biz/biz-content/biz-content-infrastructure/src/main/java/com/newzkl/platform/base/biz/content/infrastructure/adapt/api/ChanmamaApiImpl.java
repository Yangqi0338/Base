package com.newzkl.platform.base.biz.content.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.content.domain.adapt.api.ChanmamaApi;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.ChanmamaGateway;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaCalendarItemDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaCalendarQueryDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaDayDetailDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaDayQueryDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaDayTrendDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaHotspotDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaTrendPointDTO;
import com.newzkl.platform.base.biz.content.model.dto.MarketingTrendDTO;
import com.newzkl.platform.base.biz.content.model.req.MarketingCalendarReq;
import com.newzkl.platform.base.biz.content.model.req.MarketingDayReq;
import com.newzkl.platform.base.biz.content.model.res.MarketingCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingHotspotInfo;
import com.newzkl.platform.base.biz.content.model.res.MarketingTrendPointInfo;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.content.MarketingEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * 蝉妈妈数据源端口实现
 *
 * <p>负责入参/出参的项目格式转换, 不缓存数据; 数据由每日同步落库</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class ChanmamaApiImpl implements ChanmamaApi {

    /**
     * 上游时间戳时区
     */
    private static final ZoneId SOURCE_ZONE = ZoneId.of("Asia/Shanghai");

    private final ChanmamaGateway chanmamaGateway;

    @Override
    public List<MarketingCalendarRes> marketingCalendar(MarketingCalendarReq req) {
        return toCalendarRes(chanmamaGateway.marketingCalendar(calendarQuery(req)));
    }

    @Override
    public List<MarketingHotspotInfo> dayDetail(MarketingDayReq req) {
        return toHotspotInfos(chanmamaGateway.dayDetail(dayQuery(req)));
    }

    @Override
    public MarketingTrendDTO dayTrend(MarketingDayReq req) {
        return toTrendDTO(chanmamaGateway.dayTrend(dayQuery(req)));
    }

    /**
     * 转换营销日历查询入参
     *
     * @param req 平台查询入参
     * @return 上游查询实体
     */
    private ChanmamaCalendarQueryDTO calendarQuery(MarketingCalendarReq req) {
        ChanmamaCalendarQueryDTO query = new ChanmamaCalendarQueryDTO();
        query.setStartTime(req.getStartTime());
        query.setEndTime(req.getEndTime());
        return query;
    }

    /**
     * 转换单日查询入参
     *
     * @param req 平台查询入参
     * @return 上游查询实体
     */
    private ChanmamaDayQueryDTO dayQuery(MarketingDayReq req) {
        ChanmamaDayQueryDTO query = new ChanmamaDayQueryDTO();
        query.setDay(req.getDay());
        query.setTitle(req.getTitle());
        query.setFestivalType(req.getFestivalType());
        return query;
    }

    /**
     * 转换营销日历出参
     *
     * @param items 上游节点
     * @return 平台节点
     */
    List<MarketingCalendarRes> toCalendarRes(List<ChanmamaCalendarItemDTO> items) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        return items.stream().map(this::toCalendarRes).toList();
    }

    /**
     * 转换单个营销日历节点
     *
     * @param item 上游节点
     * @return 平台节点
     */
    private MarketingCalendarRes toCalendarRes(ChanmamaCalendarItemDTO item) {
        MarketingCalendarRes res = new MarketingCalendarRes();
        res.setDay(formatDate(item.getDay()));
        res.setEndDay(formatDate(item.getEndDay()));
        res.setFestivalType(MarketingEnum.FestivalType.getByCode(item.getFestivalType()));
        res.setRangeText(item.getRangeText());
        res.setSurge(CommonEnum.YesOrNo.getByCode(item.getShowSurgeTag()));
        res.setTitle(item.getTitle());
        return res;
    }

    /**
     * 转换热点列表
     *
     * @param data 上游详情
     * @return 平台热点列表
     */
    List<MarketingHotspotInfo> toHotspotInfos(ChanmamaDayDetailDTO data) {
        if (data == null || data.getHotspots() == null || data.getHotspots().isEmpty()) {
            return List.of();
        }
        return data.getHotspots().stream().map(this::toHotspotInfo).toList();
    }

    /**
     * 转换单个热点
     *
     * @param dto 上游热点
     * @return 平台热点
     */
    private MarketingHotspotInfo toHotspotInfo(ChanmamaHotspotDTO dto) {
        MarketingHotspotInfo res = new MarketingHotspotInfo();
        res.setTitle(dto.getTitle());
        res.setHotScore(dto.getHotScore());
        res.setIndex(dto.getIndex());
        res.setRecommend(CommonEnum.YesOrNo.getByCode(dto.getIsAiRecommend()));
        res.setPlatformHot(CommonEnum.YesOrNo.getByCode(dto.getIsHot()));
        res.setLastYearHot(CommonEnum.YesOrNo.getByCode(dto.getIsLastYearHotspot()));
        res.setNewHot(CommonEnum.YesOrNo.getByCode(dto.getIsNew()));
        return res;
    }

    /**
     * 转换单日趋势
     *
     * @param data 上游趋势
     * @return 平台趋势
     */
    MarketingTrendDTO toTrendDTO(ChanmamaDayTrendDTO data) {
        MarketingTrendDTO result = new MarketingTrendDTO();
        if (data == null) {
            result.setTrends(List.of());
            result.setLastYearTrends(List.of());
            return result;
        }
        result.setTrends(toTrendPoints(data.getTrends()));
        result.setLastYearTrends(toTrendPoints(data.getLastYearTrends()));
        return result;
    }

    /**
     * 转换趋势点列表
     *
     * @param points 上游趋势点
     * @return 平台趋势点
     */
    List<MarketingTrendPointInfo> toTrendPoints(List<ChanmamaTrendPointDTO> points) {
        if (points == null || points.isEmpty()) {
            return List.of();
        }
        return points.stream().map(this::toTrendPointInfo).toList();
    }

    /**
     * 转换单个趋势点
     *
     * @param dto 上游趋势点
     * @return 平台趋势点
     */
    private MarketingTrendPointInfo toTrendPointInfo(ChanmamaTrendPointDTO dto) {
        MarketingTrendPointInfo res = new MarketingTrendPointInfo();
        res.setDate(formatDate(dto.getTimestamp()));
        res.setAwemeCount(dto.getAwemeCount());
        return res;
    }

    /**
     * 秒级时间戳转东八区日期
     *
     * @param epochSeconds 秒级时间戳
     * @return 日期, 空值返回 null
     */
    private LocalDate formatDate(Long epochSeconds) {
        if (epochSeconds == null) {
            return null;
        }
        return Instant.ofEpochSecond(epochSeconds).atZone(SOURCE_ZONE).toLocalDate();
    }
}
