package com.newzkl.platform.base.biz.content.infrastructure.adapt.api;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.content.domain.adapt.api.ChanmamaApi;
import com.newzkl.platform.base.biz.content.domain.config.ChanmamaProperties;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.ChanmamaGateway;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaCalendarItemDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaCalendarQueryDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaDayDetailDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaDayQueryDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaDayTrendDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaHotspotDTO;
import com.newzkl.platform.base.biz.content.infrastructure.gateway.dto.ChanmamaTrendPointDTO;
import com.newzkl.platform.base.biz.content.model.req.MarketingCalendarReq;
import com.newzkl.platform.base.biz.content.model.req.MarketingDayReq;
import com.newzkl.platform.base.biz.content.model.res.MarketingCalendarRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingDayDetailRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingDayTrendRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingHotspotRes;
import com.newzkl.platform.base.biz.content.model.res.MarketingTrendPointRes;
import com.newzkl.platform.base.common.core.model.enums.CacheKey;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.ddd.model.enums.content.MarketingEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

/**
 * 蝉妈妈数据源端口实现
 *
 * <p>缓存优先, 未命中时经网关回源并写 Redis; 入参与出参均在此转换为项目格式</p>
 *
 * @author KC
 */
@Slf4j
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
        String key = StrUtil.format(CacheKey.MARKETING_CALENDAR, req.getStartTime(), req.getEndTime());
        List<ChanmamaCalendarItemDTO> cached = getCalendar(key);
        if (cached != null) {
            return toCalendarRes(cached);
        }
        log.info("营销日历回源, key={}", key);
        List<ChanmamaCalendarItemDTO> data = chanmamaGateway.marketingCalendar(calendarQuery(req));
        List<ChanmamaCalendarItemDTO> result = data == null ? List.of() : data;
        RedisUtil.set(key, JSONUtil.toJsonStr(result), ChanmamaProperties.calendarTtlSeconds);
        return toCalendarRes(result);
    }

    @Override
    public MarketingDayDetailRes dayDetail(MarketingDayReq req) {
        String key = StrUtil.format(CacheKey.MARKETING_DAY_DETAIL,
                req.getDay(), req.getFestivalType(), req.getTitle());
        ChanmamaDayDetailDTO cached = getDayDetail(key);
        if (cached != null) {
            return toDayDetailRes(cached);
        }
        log.info("营销单日热点回源, key={}", key);
        ChanmamaDayDetailDTO data = chanmamaGateway.dayDetail(dayQuery(req));
        if (data != null) {
            RedisUtil.set(key, JSONUtil.toJsonStr(data), ChanmamaProperties.dayTtlSeconds);
        }
        return toDayDetailRes(data);
    }

    @Override
    public MarketingDayTrendRes dayTrend(MarketingDayReq req) {
        String key = StrUtil.format(CacheKey.MARKETING_DAY_TREND,
                req.getDay(), req.getFestivalType(), req.getTitle());
        ChanmamaDayTrendDTO cached = getDayTrend(key);
        if (cached != null) {
            return toDayTrendRes(cached);
        }
        log.info("营销单日趋势回源, key={}", key);
        ChanmamaDayTrendDTO data = chanmamaGateway.dayTrend(dayQuery(req));
        if (data != null) {
            RedisUtil.set(key, JSONUtil.toJsonStr(data), ChanmamaProperties.dayTtlSeconds);
        }
        return toDayTrendRes(data);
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
        MarketingEnum.FestivalType festivalType = MarketingEnum.FestivalType.getByCode(item.getFestivalType());
        res.setFestivalType(festivalType);
        res.setFestivalTypeDesc(festivalType == null ? null : festivalType.getValue());
        res.setRangeText(item.getRangeText());
        res.setSurge(CommonEnum.YesOrNo.getByCode(item.getShowSurgeTag()));
        res.setTitle(item.getTitle());
        return res;
    }

    /**
     * 转换单日热点详情
     *
     * @param data 上游详情
     * @return 平台详情
     */
    MarketingDayDetailRes toDayDetailRes(ChanmamaDayDetailDTO data) {
        MarketingDayDetailRes result = new MarketingDayDetailRes();
        if (data == null || data.getHotspots() == null || data.getHotspots().isEmpty()) {
            result.setHotspots(List.of());
            return result;
        }
        result.setHotspots(data.getHotspots().stream().map(this::toHotspotRes).toList());
        return result;
    }

    /**
     * 转换单个热点
     *
     * @param dto 上游热点
     * @return 平台热点
     */
    private MarketingHotspotRes toHotspotRes(ChanmamaHotspotDTO dto) {
        MarketingHotspotRes res = new MarketingHotspotRes();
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
    MarketingDayTrendRes toDayTrendRes(ChanmamaDayTrendDTO data) {
        MarketingDayTrendRes result = new MarketingDayTrendRes();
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
    private List<MarketingTrendPointRes> toTrendPoints(List<ChanmamaTrendPointDTO> points) {
        if (points == null || points.isEmpty()) {
            return List.of();
        }
        return points.stream().map(this::toTrendPointRes).toList();
    }

    /**
     * 转换单个趋势点
     *
     * @param dto 上游趋势点
     * @return 平台趋势点
     */
    private MarketingTrendPointRes toTrendPointRes(ChanmamaTrendPointDTO dto) {
        MarketingTrendPointRes res = new MarketingTrendPointRes();
        res.setDate(formatDate(dto.getTimestamp()));
        res.setAwemeCount(dto.getAwemeCount());
        return res;
    }

    /**
     * 秒级时间戳转东八区日期
     *
     * @param epochSeconds 秒级时间戳
     * @return yyyy-MM-dd, 空值返回 null
     */
    private String formatDate(Long epochSeconds) {
        if (epochSeconds == null) {
            return null;
        }
        return Instant.ofEpochSecond(epochSeconds).atZone(SOURCE_ZONE).toLocalDate().toString();
    }

    /**
     * 读取营销日历缓存
     *
     * @param key 缓存键
     * @return 上游节点, 未命中返回 null
     */
    private List<ChanmamaCalendarItemDTO> getCalendar(String key) {
        String json = RedisUtil.get(key);
        if (StrUtil.isBlank(json)) {
            return null;
        }
        try {
            return JSONUtil.toList(json, ChanmamaCalendarItemDTO.class);
        } catch (Exception e) {
            removeDirtyKey(key);
            return null;
        }
    }

    /**
     * 读取单日热点详情缓存
     *
     * @param key 缓存键
     * @return 上游详情, 未命中返回 null
     */
    private ChanmamaDayDetailDTO getDayDetail(String key) {
        String json = RedisUtil.get(key);
        if (StrUtil.isBlank(json)) {
            return null;
        }
        try {
            return JSONUtil.toBean(json, ChanmamaDayDetailDTO.class);
        } catch (Exception e) {
            removeDirtyKey(key);
            return null;
        }
    }

    /**
     * 读取单日趋势缓存
     *
     * @param key 缓存键
     * @return 上游趋势, 未命中返回 null
     */
    private ChanmamaDayTrendDTO getDayTrend(String key) {
        String json = RedisUtil.get(key);
        if (StrUtil.isBlank(json)) {
            return null;
        }
        try {
            return JSONUtil.toBean(json, ChanmamaDayTrendDTO.class);
        } catch (Exception e) {
            removeDirtyKey(key);
            return null;
        }
    }

    /**
     * 清理无法反序列化的脏键
     *
     * @param key 缓存键
     */
    private void removeDirtyKey(String key) {
        log.warn("营销缓存解析失败, 清理脏键: {}", key);
        RedisUtil.del(key);
    }
}
